package edu.chemistry.entity;

import com.google.common.base.Optional;
import edu.chemistry.item.BalloonItem;
import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * A floating balloon. It can be tied to a fence or wall, or to a mob. Light mobs get carried away; heavier ones keep it
 * hovering over them. Arrows, punches or bumping into a ceiling pop it.
 */
public class BalloonEntity extends Entity {
    private static final DataParameter<Integer> COLOR = EntityDataManager.createKey(BalloonEntity.class, DataSerializers.VARINT);
    /** the fence or wall it's tied to */
    private static final DataParameter<Optional<BlockPos>> KNOT = EntityDataManager.createKey(BalloonEntity.class, DataSerializers.OPTIONAL_BLOCK_POS);
    /** the network id of the mob (or boat) it's tied to, or -1 */
    private static final DataParameter<Integer> HOLDER = EntityDataManager.createKey(BalloonEntity.class, DataSerializers.VARINT);

    /** distance between the balloon and what it is tied to */
    public static final double STRING_LENGTH = 1.6;
    private static final int FREE_LIFETIME = 600;
    private static final int LIFT_HEIGHT = 40;
    /** a heavy mob that falls further than this while held by a balloon makes the balloon pop (Bedrock) */
    private static final double HEAVY_FALL_LIMIT = 16.0;
    /** how far the balloon can drift from over its mob before the lead goes tight and starts pulling the mob */
    private static final double LEAD_SLACK = 0.9;
    /** the furthest the balloon can get from over its mob (the lead doesn't stretch) */
    private static final double LEAD_REACH = 2.4;

    private UUID holderUuid;
    private int freeTicks;
    private double liftStartY = Double.NaN;
    private double fallStartY = Double.NaN;
    /** how far a punch has knocked a tied balloon away from its resting spot; springs back over time */
    private Vec3d swing = Vec3d.ZERO;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    public BalloonEntity(World world) {
        super(world);
        this.setSize(0.4F, 0.4F);
    }

    public static BalloonEntity create(World world, EnumDyeColor color, Vec3d pos) {
        BalloonEntity balloon = new BalloonEntity(world);
        balloon.setColor(color);
        balloon.setPosition(pos.x, pos.y, pos.z);
        return balloon;
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(COLOR, EnumDyeColor.WHITE.getMetadata());
        this.dataManager.register(KNOT, Optional.absent());
        this.dataManager.register(HOLDER, -1);
    }

    public EnumDyeColor getColor() {
        return EnumDyeColor.byMetadata(this.dataManager.get(COLOR));
    }

    public void setColor(EnumDyeColor color) {
        this.dataManager.set(COLOR, color.getMetadata());
    }

    public void attachTo(Entity entity) {
        this.detach();
        this.holderUuid = entity.getUniqueID();
        this.dataManager.set(HOLDER, entity.getEntityId());
        this.liftStartY = Double.NaN;
        this.fallStartY = Double.NaN;
        this.setPosition(entity.posX, entity.posY + entity.height + STRING_LENGTH, entity.posZ);
        if (!isLight(entity)) {
            // the balloon reaches the end of its string and yanks a heavy mob up a fraction of a block
            entity.motionY += 0.3;
            entity.velocityChanged = true;
        }
    }

    /** Ties the balloon to a fence or wall. */
    public void attachTo(BlockPos knot) {
        this.detach();
        this.dataManager.set(KNOT, Optional.of(knot.toImmutable()));
        this.setPosition(knot.getX() + 0.5, knot.getY() + 1.0 + STRING_LENGTH, knot.getZ() + 0.5);
    }

    public void detach() {
        this.holderUuid = null;
        this.dataManager.set(HOLDER, -1);
        this.dataManager.set(KNOT, Optional.absent());
        this.freeTicks = 0;
    }

    /** the mob (or boat) the balloon is tied to, if any */
    public Entity getAttachedEntity() {
        int id = this.dataManager.get(HOLDER);
        return id < 0 ? null : this.world.getEntityByID(id);
    }

    /** the fence or wall the balloon is tied to, or null */
    public BlockPos getKnot() {
        return this.dataManager.get(KNOT).orNull();
    }

    public boolean isTied() {
        return this.dataManager.get(HOLDER) >= 0 || this.holderUuid != null || this.dataManager.get(KNOT).isPresent();
    }

    /** where in its sway this balloon starts (0..2pi), so balloons next to each other don't sway in step */
    public float swayPhase() {
        return (this.getUniqueID().hashCode() & 0xFFFF) / 65536.0F * (float) (Math.PI * 2.0);
    }

    /** each balloon sways a little faster or slower than the others (0.8..1.2) */
    public float swayRate() {
        return 0.8F + ((this.getUniqueID().hashCode() >>> 16) & 0xFF) / 255.0F * 0.4F;
    }

    /** the balloons tied to the fence or wall at {@code pos} */
    public static List<BalloonEntity> balloonsOn(World world, BlockPos pos) {
        return world.getEntitiesWithinAABB(BalloonEntity.class, new AxisAlignedBB(pos).grow(4.0), b -> pos.equals(b.getKnot()));
    }

    /**
     * Clicking a fence or wall a balloon is tied to unties the balloons there, like a vanilla lead knot.
     * @return true if there was a balloon to untie
     */
    public static boolean untieFrom(World world, BlockPos pos) {
        List<BalloonEntity> balloons = balloonsOn(world, pos);
        if (balloons.isEmpty()) return false;
        if (!world.isRemote) {
            for (BalloonEntity b : balloons) b.untie();
        }
        return true;
    }

    /** let go: the balloon rises quickly into the air */
    public void untie() {
        this.detach();
        this.motionX = 0.0;
        this.motionY = 0.8;
        this.motionZ = 0.0;
        this.playSound(SoundEvents.ENTITY_LEASHKNOT_BREAK, 1.0F, 1.0F);
    }

    /** whether a balloon is already tied to the fence or wall at {@code pos} */
    public static boolean hasBalloonOn(World world, BlockPos pos) {
        return !balloonsOn(world, pos).isEmpty();
    }

    public static boolean hasBalloon(Entity entity) {
        return !entity.world.getEntitiesWithinAABB(BalloonEntity.class, entity.getEntityBoundingBox().grow(6.0),
            b -> entity.getUniqueID().equals(b.holderUuid) || b.getAttachedEntity() == entity).isEmpty();
    }

    /** Bedrock's balloon mass for each mob (anything not listed counts as 1.0). */
    private static final Map<String, Float> MASS = new HashMap<>();

    static {
        MASS.put("rabbit", 0.4F);
        MASS.put("squid", 0.5F);
        MASS.put("chicken", 0.6F);
        MASS.put("skeleton_horse", 0.6F);
        MASS.put("ocelot", 0.7F);
        MASS.put("pig", 0.75F);
        MASS.put("sheep", 0.75F);
        MASS.put("wolf", 0.8F);
        MASS.put("villager_golem", 2.0F);
    }

    public static float mass(Entity entity) {
        ResourceLocation key = EntityList.getKey(entity);
        Float m = key == null ? null : MASS.get(key.getPath());
        return m == null ? 1.0F : m;
    }

    /** Mass 1 or less: the balloon carries the mob away. Heavier (iron golems) stay on the ground. */
    public static boolean isLight(Entity entity) {
        return mass(entity) <= 1.0F;
    }

    // smooth movement on the client (the server sends where it is every couple of ticks)
    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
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
                this.lerpSteps--;
                this.setPosition(x, y, z);
            }
            return;
        }
        WorldServer level = (WorldServer) this.world;
        double bob = Math.sin(this.ticksExisted * 0.08 * this.swayRate() + this.swayPhase()) * 0.05;

        BlockPos knot = this.getKnot();
        if (knot != null) {
            if (!BalloonItem.isFenceOrWall(level.getBlockState(knot).getBlock())) {
                this.untie();
            } else {
                Vec3d target = this.swung(new Vec3d(knot.getX() + 0.5, knot.getY() + 1.0 + STRING_LENGTH + bob, knot.getZ() + 0.5));
                this.motionX = (target.x - this.posX) * 0.3;
                this.motionY = (target.y - this.posY) * 0.3;
                this.motionZ = (target.z - this.posZ) * 0.3;
                this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
                if (this.collidedHorizontally || this.collidedVertically && this.motionY > 0.01) this.pop();
            }
            return;
        }

        Entity attached = this.getAttachedEntity();
        if (attached == null && this.holderUuid != null) {
            // just loaded: find the mob it was tied to again
            attached = level.getEntityFromUuid(this.holderUuid);
            if (attached != null) {
                this.dataManager.set(HOLDER, attached.getEntityId());
            } else if (this.ticksExisted > 40) {
                this.holderUuid = null;
            } else {
                return;
            }
        }
        if (attached != null) {
            if (attached.isDead || attached.world != level) {
                this.detach();
                return;
            }
            if (isLight(attached)) {
                if (Double.isNaN(this.liftStartY)) this.liftStartY = attached.posY;
                attached.motionX *= 0.9;
                attached.motionY = Math.max(attached.motionY, 0.2);
                attached.motionZ *= 0.9;
                attached.fallDistance = 0.0F;
                attached.velocityChanged = true;
                if (attached.posY > this.liftStartY + LIFT_HEIGHT || attached.posY > level.getHeight()) {
                    // carried high into the sky: the balloon pops and the mob falls back to the ground
                    this.pop();
                    return;
                }
            } else {
                this.liftStartY = Double.NaN;
                if (attached.onGround) {
                    this.fallStartY = Double.NaN;
                } else {
                    if (Double.isNaN(this.fallStartY)) this.fallStartY = attached.posY;
                    if (this.fallStartY - attached.posY > HEAVY_FALL_LIMIT) {
                        // the balloon gives up once its heavy mob has fallen more than 16 blocks: it pops and the mob drops
                        this.pop();
                        return;
                    }
                    if (attached.motionY < -0.08) {
                        // heavy mobs only fall slowly while a balloon holds them
                        attached.motionY = -0.08;
                        attached.fallDistance = 0.0F;
                        attached.velocityChanged = true;
                    }
                }
            }
            this.followOnLead(attached, bob);
            if (this.collidedVertically && this.motionY > 0.01) this.pop();
            return;
        }

        // free floating
        this.freeTicks++;
        this.motionX *= 0.9;
        this.motionY = Math.min(this.motionY + 0.06, 1.0);
        this.motionZ *= 0.9;
        this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
        if (this.collidedVertically || this.collidedHorizontally) {
            this.pop();
        } else if (this.freeTicks > FREE_LIFETIME || this.posY > level.getHeight() + 32) {
            this.setDead();
        }
    }

    /**
     * Tied to a mob, the balloon and the mob pull on each other through the lead, like a mob being led by a player:
     * the balloon trails behind a walking mob, and when the balloon is knocked away the lead goes tight and the mob is
     * dragged along after it, lagging behind.
     */
    private void followOnLead(Entity mob, double bob) {
        double hx = this.posX - mob.posX;
        double hz = this.posZ - mob.posZ;
        double h = Math.sqrt(hx * hx + hz * hz);
        // the balloon drifts back over its mob, keeping some of its own momentum
        double vx = this.motionX * 0.88 - hx * 0.02;
        double vz = this.motionZ * 0.88 - hz * 0.02;
        if (h > LEAD_SLACK) {
            // lead pulled tight: tug the mob toward the balloon (light mobs more than heavy ones)
            double pull = (h - LEAD_SLACK) * 0.16 / Math.max(0.4F, mass(mob));
            mob.motionX += hx / h * pull;
            mob.motionZ += hz / h * pull;
            mob.velocityChanged = true;
            // and the mob holds the balloon back
            vx -= hx / h * (h - LEAD_SLACK) * 0.05;
            vz -= hz / h * (h - LEAD_SLACK) * 0.05;
        }
        // further out on its lead, the balloon hangs a little lower
        double reach = Math.min(h, STRING_LENGTH);
        double drop = STRING_LENGTH - Math.sqrt(STRING_LENGTH * STRING_LENGTH - reach * reach);
        double targetY = mob.posY + mob.height + STRING_LENGTH + bob - drop;
        this.motionX = vx;
        this.motionY = (targetY - this.posY) * 0.5;
        this.motionZ = vz;
        this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
        // the lead doesn't stretch
        hx = this.posX - mob.posX;
        hz = this.posZ - mob.posZ;
        h = Math.sqrt(hx * hx + hz * hz);
        if (h > LEAD_REACH) {
            this.setPosition(mob.posX + hx / h * LEAD_REACH, this.posY, mob.posZ + hz / h * LEAD_REACH);
        }
    }

    public void pop() {
        if (this.world instanceof WorldServer && !this.isDead) {
            WorldServer level = (WorldServer) this.world;
            int rgb = this.getColor().getColorValue();
            float r = Math.max(0.001F, ((rgb >> 16) & 255) / 255.0F);
            float g = ((rgb >> 8) & 255) / 255.0F;
            float b = (rgb & 255) / 255.0F;
            for (int i = 0; i < 16; i++) {
                level.spawnParticle(EnumParticleTypes.REDSTONE, this.posX + this.rand.nextGaussian() * 0.25, this.posY + 0.3 + this.rand.nextGaussian() * 0.3,
                    this.posZ + this.rand.nextGaussian() * 0.25, 0, r, g, b, 1.0);
            }
            level.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, this.posX, this.posY + 0.3, this.posZ, 4, 0.2, 0.2, 0.2, 0.01);
            level.playSound(null, this.posX, this.posY, this.posZ, EduSounds.BALLOON_POP, SoundCategory.NEUTRAL, 10.0F,
                1.75F + this.rand.nextFloat() * 0.25F);
            this.setDead();
        }
    }

    /** Rest position of a tied balloon, pushed sideways by any recent punch (kept within the string's reach). */
    private Vec3d swung(Vec3d rest) {
        this.swing = this.swing.scale(0.9);
        if (this.swing.lengthSquared() < 1.0E-4) {
            this.swing = Vec3d.ZERO;
            return rest;
        }
        Vec3d off = this.swing;
        if (off.length() > STRING_LENGTH) off = off.normalize().scale(STRING_LENGTH);
        // swinging on a string: the further out it goes, the lower it hangs
        double drop = STRING_LENGTH - Math.sqrt(Math.max(0.0, STRING_LENGTH * STRING_LENGTH - (off.x * off.x + off.z * off.z)));
        return rest.add(off.x, off.y - drop, off.z);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (this.world.isRemote || this.isDead || this.isEntityInvulnerable(source)) return false;
        Entity attacker = source.getTrueSource();
        if (attacker != null && source.getImmediateSource() == attacker) {
            // a punch (left click) knocks the balloon away in the direction you are facing instead of popping it
            Vec3d dir = attacker.getLookVec();
            Vec3d push = new Vec3d(dir.x, Math.max(dir.y, 0.0) * 0.5 + 0.1, dir.z).normalize();
            if (this.getAttachedEntity() != null) {
                // knocked away on its lead: the balloon flies off and drags its mob along behind it
                this.motionX += push.x * 1.6;
                this.motionZ += push.z * 1.6;
            } else if (this.isTied()) {
                this.swing = this.swing.add(push.scale(1.2));
            } else {
                this.motionX += push.x * 0.6;
                this.motionY += push.y * 0.6;
                this.motionZ += push.z * 0.6;
            }
            this.velocityChanged = true;
            this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.BLOCK_CLOTH_HIT, SoundCategory.NEUTRAL, 0.6F, 1.6F);
            return true;
        }
        // arrows, explosions and the like pop it
        this.pop();
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    public boolean canBeAttackedWithItem() {
        return true;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.isTied()) {
            if (!this.world.isRemote) this.untie();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(EduItems.BALLOONS.get(this.getColor()));
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 128.0 * 128.0;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.setColor(EnumDyeColor.byMetadata(tag.getInteger("Color")));
        this.holderUuid = tag.hasUniqueId("Attached") ? tag.getUniqueId("Attached") : null;
        if (tag.hasKey("Knot", 10)) this.dataManager.set(KNOT, Optional.of(NBTUtil.getPosFromTag(tag.getCompoundTag("Knot"))));
        if (tag.hasKey("WallKnot", 10)) this.dataManager.set(KNOT, Optional.of(NBTUtil.getPosFromTag(tag.getCompoundTag("WallKnot"))));
        this.freeTicks = tag.getInteger("FreeTicks");
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("Color", this.getColor().getMetadata());
        Entity holder = this.getAttachedEntity();
        UUID uuid = holder != null ? holder.getUniqueID() : this.holderUuid;
        if (uuid != null) tag.setUniqueId("Attached", uuid);
        BlockPos knot = this.getKnot();
        if (knot != null) tag.setTag("Knot", NBTUtil.createPosTag(knot));
        tag.setInteger("FreeTicks", this.freeTicks);
    }
}
