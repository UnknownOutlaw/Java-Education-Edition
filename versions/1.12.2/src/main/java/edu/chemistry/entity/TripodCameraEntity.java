package edu.chemistry.entity;

import edu.chemistry.EduRules;
import edu.chemistry.item.EduHooks;
import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * A camera set up on its tripod. Use it and it turns to watch you, flashes like lit TNT for a few seconds, takes
 * your picture from its own lens, then vanishes in a puff.
 * Like Education's: 2 hearts, falls, hurt but never killed by fire, gone in a puff when broken, and drops nothing.
 */
public class TripodCameraEntity extends Entity {
    private static final DataParameter<Integer> TIMER = EntityDataManager.createKey(TripodCameraEntity.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> TARGET = EntityDataManager.createKey(TripodCameraEntity.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> SHOTS = EntityDataManager.createKey(TripodCameraEntity.class, DataSerializers.VARINT);
    /** how long the camera counts down (flashing) before it takes the picture */
    public static final int COUNTDOWN = 60;

    private float health = 4.0F;
    /** pictures this client has already taken for (so each shot is only taken once) */
    private int seenShots = -1;
    /** ticks until the camera goes away after taking its picture (-1 = not going) */
    private int despawn = -1;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw, lerpPitch;

    public TripodCameraEntity(World world) {
        super(world);
        this.setSize(0.75F, 1.8F);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(TIMER, 0);
        this.dataManager.register(TARGET, -1);
        this.dataManager.register(SHOTS, 0);
    }

    @Override
    public float getEyeHeight() {
        return 1.56F;
    }

    /** ticks left before the picture (0 when idle) */
    public int getTimer() {
        return this.dataManager.get(TIMER);
    }

    private EntityPlayer target() {
        Entity e = this.world.getEntityByID(this.dataManager.get(TARGET));
        return e instanceof EntityPlayer ? (EntityPlayer) e : null;
    }

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYaw = yaw;
        this.lerpPitch = pitch;
        this.lerpSteps = teleport ? 1 : 3;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityPlayer target = this.target();
        if (this.world.isRemote) {
            if (this.lerpSteps > 0) {
                double x = this.posX + (this.lerpX - this.posX) / this.lerpSteps;
                double y = this.posY + (this.lerpY - this.posY) / this.lerpSteps;
                double z = this.posZ + (this.lerpZ - this.posZ) / this.lerpSteps;
                this.rotationYaw += MathHelper.wrapDegrees(this.lerpYaw - this.rotationYaw) / this.lerpSteps;
                this.rotationPitch += (this.lerpPitch - this.rotationPitch) / this.lerpSteps;
                this.lerpSteps--;
                this.setPosition(x, y, z);
            }
            // once clicked, a wisp of smoke rises from the top of the camera (like a torch's) until it takes the picture
            if (this.getTimer() > 0 && this.rand.nextInt(4) == 0) {
                this.world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, this.posX, this.posY + 29.0 / 16.0 + 0.05, this.posZ, 0.0, 0.0, 0.0);
            }
            int shots = this.dataManager.get(SHOTS);
            if (this.seenShots < 0) this.seenShots = shots;
            if (shots != this.seenShots) {
                this.seenShots = shots;
                // the countdown finished: the player who started it gets the picture, taken through this camera
                if (target != null && EduHooks.isLocalPlayer.test(target) && EduRules.clientEnabled) {
                    this.faceToward(target);
                    EduHooks.takePicture.accept(false, this);
                }
            }
            return;
        }
        int timer = this.getTimer();
        if (timer > 0) {
            if (target == null || target.isDead || target.getDistanceSq(this) > 64.0 * 64.0) {
                this.dataManager.set(TIMER, 0);
            } else {
                // keep watching the player while counting down
                this.faceToward(target);
                if (timer == 1) {
                    this.world.playSound(null, this.posX, this.posY + this.getEyeHeight(), this.posZ, EduSounds.CAMERA_TAKE_PICTURE, SoundCategory.PLAYERS, 1.0F, 1.0F);
                    this.dataManager.set(SHOTS, this.dataManager.get(SHOTS) + 1);
                    // like Education's, the camera vanishes once it has taken the picture (a moment later, so the
                    // player's game can still look through it for the shot)
                    this.despawn = 20;
                }
                this.dataManager.set(TIMER, timer - 1);
            }
        }
        if (this.despawn > 0 && --this.despawn == 0) {
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, this.posX, this.posY + 1.2, this.posZ, 12, 0.2, 0.4, 0.2, 0.02);
            this.setDead();
            return;
        }
        if (!this.onGround) this.motionY -= 0.08;
        this.motionX = 0.0;
        this.motionZ = 0.0;
        this.move(MoverType.SELF, 0.0, this.motionY, 0.0);
        this.motionY = this.onGround ? 0.0 : this.motionY * 0.98;
    }

    /** turn the camera to look at this player's face */
    public void faceToward(EntityPlayer player) {
        double dx = player.posX - this.posX;
        double dy = (player.posY + player.getEyeHeight()) - (this.posY + this.getEyeHeight());
        double dz = player.posZ - this.posZ;
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) -(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI));
        this.rotationYaw = yaw;
        this.rotationPitch = MathHelper.clamp(pitch, -60.0F, 60.0F);
        this.prevRotationYaw = this.rotationYaw;
        this.prevRotationPitch = this.rotationPitch;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.world.isRemote) return EduRules.clientEnabled;
        if (!EduRules.enabled(this.world)) return false;
        if (this.getTimer() == 0 && this.despawn < 0) {
            this.dataManager.set(TARGET, player.getEntityId());
            this.dataManager.set(TIMER, COUNTDOWN);
            this.faceToward(player);
            this.playSound(SoundEvents.UI_BUTTON_CLICK, 0.6F, 1.6F);
        }
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (this.world.isRemote || this.isDead || this.isEntityInvulnerable(source)) return false;
        // fire, lava and the like hurt it but never break it
        if (source.isFireDamage()) return false;
        this.health -= damage;
        this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_ARMORSTAND_HIT, SoundCategory.NEUTRAL, 1.0F, 1.0F);
        Entity attacker = source.getTrueSource();
        if (this.health <= 0.0F || attacker instanceof EntityPlayer && ((EntityPlayer) attacker).capabilities.isCreativeMode) {
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, this.posX, this.posY + 1.0, this.posZ, 12, 0.25, 0.5, 0.25, 0.02);
            this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_PLAYER_DEATH, SoundCategory.NEUTRAL, 1.0F, 1.0F);
            this.setDead();
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    /** solid: you can stand on it and walk into it, like a boat */
    @Override
    public AxisAlignedBB getCollisionBoundingBox() {
        return this.getEntityBoundingBox();
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(EduItems.CAMERA);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.health = tag.hasKey("Health") ? tag.getFloat("Health") : 4.0F;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setFloat("Health", this.health);
    }
}
