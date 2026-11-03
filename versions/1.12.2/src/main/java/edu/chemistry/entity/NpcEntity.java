package edu.chemistry.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.registry.EduItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Education Edition's NPC: an immobile character with a name, a skin, a line of dialog and buttons that run commands
 * or open web links. Anyone can talk to it; only World Builders can place, edit or remove it.
 */
public class NpcEntity extends Entity {
    private static final DataParameter<String> SKIN = EntityDataManager.createKey(NpcEntity.class, DataSerializers.STRING);
    private static final DataParameter<String> DIALOG = EntityDataManager.createKey(NpcEntity.class, DataSerializers.STRING);
    private static final DataParameter<String> ACTIONS = EntityDataManager.createKey(NpcEntity.class, DataSerializers.STRING);
    /** where the head is looking (the body's direction is the entity's own rotation) */
    private static final DataParameter<Float> HEAD_YAW = EntityDataManager.createKey(NpcEntity.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> HEAD_PITCH = EntityDataManager.createKey(NpcEntity.class, DataSerializers.FLOAT);

    /** Bedrock's skin packs, in the order the skin picker shows them */
    public static final String[][] SKIN_PACKS = {
        {"npc", "10"}, {"scientist", "10"}, {"teacher", "5"}, {"agriculture", "10"}, {"apiary", "5"}, {"businessmobs", "5"},
        {"construction", "5"}, {"everydaybusiness", "5"}, {"kiosk", "5"}};
    public static final String DEFAULT_SKIN = "npc_1";

    /** set by the client: opens the dialog (or the editor, for World Builders) */
    public static Consumer<NpcEntity> openScreen = npc -> {
    };

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    public NpcEntity(World world) {
        super(world);
        this.setSize(0.6F, 1.8F);
        this.isImmuneToFire = true;
    }

    public static List<String> skinsInPack(int pack) {
        List<String> out = new ArrayList<>();
        String[] p = SKIN_PACKS[pack];
        int count = Integer.parseInt(p[1]);
        for (int i = 1; i <= count; i++) out.add(p[0].equals("npc") ? "npc_" + i : "npc_" + p[0] + "_" + i);
        return out;
    }

    public static boolean isSkin(String skin) {
        for (int i = 0; i < SKIN_PACKS.length; i++) if (skinsInPack(i).contains(skin)) return true;
        return false;
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(SKIN, DEFAULT_SKIN);
        this.dataManager.register(DIALOG, "");
        this.dataManager.register(ACTIONS, "[]");
        this.dataManager.register(HEAD_YAW, Float.NaN);
        this.dataManager.register(HEAD_PITCH, 0.0F);
    }

    @Override
    public float getEyeHeight() {
        return 1.62F;
    }

    public String getSkin() {
        return this.dataManager.get(SKIN);
    }

    public void setSkin(String skin) {
        this.dataManager.set(SKIN, isSkin(skin) ? skin : DEFAULT_SKIN);
    }

    public String getDialog() {
        return this.dataManager.get(DIALOG);
    }

    public void setDialog(String dialog) {
        this.dataManager.set(DIALOG, dialog);
    }

    public List<NpcAction> getActions() {
        return NpcAction.listFromJson(this.dataManager.get(ACTIONS));
    }

    public void setActions(List<NpcAction> actions) {
        this.dataManager.set(ACTIONS, NpcAction.listToJson(actions).toString());
    }

    public String getNpcName() {
        return this.hasCustomName() ? this.getCustomNameTag() : "NPC";
    }

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYaw = yaw;
        this.lerpSteps = teleport ? 1 : 3;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.lerpSteps > 0) {
                double x = this.posX + (this.lerpX - this.posX) / this.lerpSteps;
                double y = this.posY + (this.lerpY - this.posY) / this.lerpSteps;
                double z = this.posZ + (this.lerpZ - this.posZ) / this.lerpSteps;
                this.rotationYaw += MathHelper.wrapDegrees(this.lerpYaw - this.rotationYaw) / this.lerpSteps;
                this.lerpSteps--;
                this.setPosition(x, y, z);
            }
            this.smoothHead();
            return;
        }
        if (this.isDead) return;
        this.lookAround();
        // NPCs don't walk, but they do fall (moving also presses pressure plates and trips tripwires, like a mob)
        if (!this.onGround) this.motionY -= 0.08;
        this.move(MoverType.SELF, 0.0, this.motionY, 0.0);
        this.motionX = 0.0;
        this.motionZ = 0.0;
        this.motionY = this.onGround ? 0.0 : this.motionY * 0.98;
    }

    // ---------------------------------------------------------------- looking around
    // It watches the nearest player within 6 blocks (and keeps watching them out to 8). With nobody close it stays
    // facing wherever it last looked. The head turns first and the body slowly follows, like a villager.
    private static final float HEAD_SPEED = 10.0F;
    private static final float BODY_SPEED = 3.0F;
    private static final float NECK = 75.0F;
    private static final double LOOK_START = 6.0;
    private static final double LOOK_KEEP = 8.0;
    private EntityPlayer lookAt;
    private float lookYaw = Float.NaN;
    private float lookPitch = Float.NaN;

    static float approachDegrees(float from, float to, float step) {
        float d = MathHelper.wrapDegrees(to - from);
        return from + MathHelper.clamp(d, -step, step);
    }

    private void lookAround() {
        float head = this.dataManager.get(HEAD_YAW);
        if (Float.isNaN(head)) head = this.rotationYaw;
        if (Float.isNaN(this.lookYaw)) this.lookYaw = head;
        if (Float.isNaN(this.lookPitch)) this.lookPitch = this.dataManager.get(HEAD_PITCH);
        if (this.lookAt != null && (this.lookAt.isDead || this.lookAt.isSpectator() || this.lookAt.getDistanceSq(this) > LOOK_KEEP * LOOK_KEEP)) {
            this.lookAt = null;
        }
        if (this.lookAt == null || this.ticksExisted % 20 == 0) {
            EntityPlayer near = this.world.getClosestPlayer(this.posX, this.posY, this.posZ, LOOK_START, false);
            if (near != null) this.lookAt = near;
        }
        if (this.lookAt != null) {
            double dx = this.lookAt.posX - this.posX;
            double dy = this.lookAt.posY + this.lookAt.getEyeHeight() - (this.posY + this.getEyeHeight());
            double dz = this.lookAt.posZ - this.posZ;
            this.lookYaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            this.lookPitch = MathHelper.clamp((float) -(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI)), -40.0F, 40.0F);
        }
        head = approachDegrees(head, this.lookYaw, HEAD_SPEED);
        float body = approachDegrees(this.rotationYaw, head, BODY_SPEED);
        float off = MathHelper.wrapDegrees(head - body);
        if (off > NECK) body = head - NECK;
        else if (off < -NECK) body = head + NECK;
        this.rotationYaw = MathHelper.wrapDegrees(body);
        this.dataManager.set(HEAD_YAW, MathHelper.wrapDegrees(head));
        float pitch = this.dataManager.get(HEAD_PITCH);
        this.dataManager.set(HEAD_PITCH, pitch + MathHelper.clamp(this.lookPitch - pitch, -HEAD_SPEED, HEAD_SPEED));
    }

    /** this client's smoothed copy of where the head is looking */
    public float headYaw = Float.NaN;
    public float headYawO = Float.NaN;
    public float headPitch;
    public float headPitchO;

    private void smoothHead() {
        float target = this.dataManager.get(HEAD_YAW);
        if (Float.isNaN(target)) target = this.rotationYaw;
        if (Float.isNaN(this.headYaw)) this.headYaw = target;
        this.headYawO = this.headYaw;
        this.headPitchO = this.headPitch;
        this.headYaw = approachDegrees(this.headYaw, target, HEAD_SPEED * 1.5F);
        float p = this.dataManager.get(HEAD_PITCH);
        this.headPitch += MathHelper.clamp(p - this.headPitch, -HEAD_SPEED * 1.5F, HEAD_SPEED * 1.5F);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (this.world.isRemote || this.isDead) return false;
        // only World Builders can remove an NPC, by hitting it
        Entity attacker = source.getTrueSource();
        if (attacker instanceof EntityPlayer && EduPermissions.isWorldBuilder((EntityPlayer) attacker)) {
            this.setDead();
            return true;
        }
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox() {
        return this.getEntityBoundingBox();
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        // anyone can talk to an NPC and use its buttons; only World Builders get the Edit button
        if (this.world.isRemote && EduRules.clientEnabled && hand == EnumHand.MAIN_HAND) openScreen.accept(this);
        return true;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(EduItems.NPC_SPAWN_EGG);
    }

    // NPC commands run as the NPC, with a command block's permission level and without chat output
    @Override
    public boolean canUseCommand(int permLevel, String commandName) {
        return permLevel <= 2;
    }

    @Override
    public boolean sendCommandFeedback() {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.setSkin(tag.hasKey("Skin") ? tag.getString("Skin") : DEFAULT_SKIN);
        this.setDialog(tag.getString("Dialog"));
        this.dataManager.set(ACTIONS, tag.hasKey("Actions") ? tag.getString("Actions") : "[]");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setString("Skin", this.getSkin());
        tag.setString("Dialog", this.getDialog());
        tag.setString("Actions", this.dataManager.get(ACTIONS));
    }

    /** A button (or an on-open / on-close trigger) on an NPC. */
    public static final class NpcAction {
        public static final String BUTTON = "button";
        public static final String ON_ENTER = "on_enter";
        public static final String ON_EXIT = "on_exit";
        public final boolean url;
        public final String name;
        public final String mode;
        public final String text;

        public NpcAction(boolean url, String name, String mode, String text) {
            this.url = url;
            this.name = name;
            this.mode = mode;
            this.text = text;
        }

        public JsonObject toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("type", this.url ? "url" : "command");
            o.addProperty("name", this.name);
            o.addProperty("mode", this.mode);
            o.addProperty("text", this.text);
            return o;
        }

        public static NpcAction fromJson(JsonObject o) {
            boolean url = "url".equals(str(o, "type"));
            String mode = str(o, "mode");
            if (url || !(mode.equals(ON_ENTER) || mode.equals(ON_EXIT))) mode = BUTTON;
            return new NpcAction(url, str(o, "name"), mode, str(o, "text"));
        }

        private static String str(JsonObject o, String key) {
            JsonElement e = o.get(key);
            return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
        }

        public static JsonArray listToJson(List<NpcAction> actions) {
            JsonArray a = new JsonArray();
            for (NpcAction action : actions) a.add(action.toJson());
            return a;
        }

        public static List<NpcAction> listFromJson(String json) {
            List<NpcAction> out = new ArrayList<>();
            try {
                for (JsonElement e : new JsonParser().parse(json).getAsJsonArray()) {
                    if (e.isJsonObject()) out.add(fromJson(e.getAsJsonObject()));
                }
            } catch (RuntimeException ignored) {
                // bad data: no actions
            }
            return out;
        }
    }
}
