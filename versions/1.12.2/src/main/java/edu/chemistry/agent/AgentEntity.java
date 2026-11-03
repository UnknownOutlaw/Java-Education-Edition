package edu.chemistry.agent;

import com.mojang.authlib.GameProfile;
import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.registry.EduItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

/**
 * Education's Agent: a small robot that belongs to one player and does what the /agent commands tell it, one block
 * at a time. Like Education's it can't be hurt, burned or pushed, floats wherever it's put, has a 27-slot inventory
 * only its owner can open, shows its owner's name in blue, and keeps the ground around it loaded while its owner is
 * online so it can work far away.
 * <p>
 * Every action happens at once on the server (so a function's next command already sees the result); players see the
 * Agent glide to its new spot, swing its arm when it works, and shrug when something can't be done.
 */
public class AgentEntity extends Entity {
    public static final int SLOTS = 27;
    /** what the Agent's last move was, for its animation: the kind in the top byte, a counter in the rest */
    private static final DataParameter<Integer> ACTION = EntityDataManager.createKey(AgentEntity.class, DataSerializers.VARINT);
    public static final int ANIM_SWING = 2;
    public static final int ANIM_SHRUG = 3;
    /** Education's Agent hits for 2.5 hearts */
    private static final float ATTACK_DAMAGE = 5.0F;
    /** the player the Agent places blocks and uses things as (who placed it counts as its owner for permissions) */
    private static final GameProfile HANDS = new GameProfile(UUID.fromString("5b8c1a7e-4f3d-4a1b-9c6e-0d2f7a8b9e10"), "[Agent]");

    private final InventoryBasic inventory = new InventoryBasic("entity.edu.agent.name", false, SLOTS) {
        @Override
        public boolean isUsableByPlayer(EntityPlayer player) {
            return !AgentEntity.this.isDead && player.getDistanceSq(AgentEntity.this) <= 64.0;
        }
    };
    private UUID owner;
    private String ownerName = "";
    private int actions;
    private int upkeep;
    /** going to another dimension (the copy there carries on, so this one isn't forgotten) */
    boolean changingDimension;
    /** removed because its player has a newer one */
    boolean replaced;

    // client: smooth movement and animation state
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;
    private int seenAction = -1;
    public int animKind;
    public float animStart = -1000.0F;
    public float walkDist;
    public float walkDistO;
    public float moveSpeed;
    public float moveSpeedO;
    /** the head turns to watch a player within 6 blocks; degrees, from the way the body faces */
    public float headYaw;
    public float headYawO;
    public float headPitch;
    public float headPitchO;
    /** nothing solid under it */
    public boolean hovering;

    public AgentEntity(World world) {
        super(world);
        this.setSize(0.6F, 0.93F);
        this.setNoGravity(true);
        this.isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(ACTION, 0);
    }

    @Override
    public float getEyeHeight() {
        return 0.75F;
    }

    // ---------------------------------------------------------------- owner

    public UUID owner() {
        return this.owner;
    }

    public void setOwner(EntityPlayerMP player) {
        this.owner = player.getUniqueID();
        this.ownerName = player.getGameProfile().getName();
        // Education shows the owner's name over the Agent, in blue
        this.setCustomNameTag(TextFormatting.BLUE + this.ownerName);
        this.setAlwaysRenderNameTag(true);
    }

    public boolean isOwner(EntityPlayer player) {
        return this.owner != null && this.owner.equals(player.getUniqueID());
    }

    public EntityPlayerMP ownerPlayer() {
        if (this.owner == null || !(this.world instanceof WorldServer)) return null;
        return this.world.getMinecraftServer().getPlayerList().getPlayerByUUID(this.owner);
    }

    public InventoryBasic inventory() {
        return this.inventory;
    }

    /** the way the Agent faces (it only ever faces north, east, south or west) */
    public EnumFacing facing() {
        return EnumFacing.fromAngle(this.rotationYaw);
    }

    public void face(EnumFacing direction) {
        this.rotationYaw = direction.getHorizontalAngle();
        this.prevRotationYaw = this.rotationYaw;
    }

    public BlockPos blockPos() {
        return new BlockPos(this);
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (this.getDistanceSq(x, y, z) > 16.0) {
            this.setPosition(x, y, z);
            this.rotationYaw = yaw;
            this.prevPosX = this.lastTickPosX = x;
            this.prevPosY = this.lastTickPosY = y;
            this.prevPosZ = this.lastTickPosZ = z;
            this.lerpSteps = 0;
            return;
        }
        // one step glides over a quarter of a second
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYaw = yaw;
        this.lerpSteps = 5;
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
            this.clientTick();
            return;
        }
        if (this.isDead) return;
        WorldServer server = (WorldServer) this.world;
        Agents.applyPending(this, server);
        // pressure plates, tripwires and portals notice it, like a mob
        this.doBlockCollisions();
        if (--this.upkeep <= 0) {
            this.upkeep = 20;
            Agents.upkeep(this, server);
        }
    }

    private void clientTick() {
        double dx = this.posX - this.prevPosX;
        double dy = this.posY - this.prevPosY;
        double dz = this.posZ - this.prevPosZ;
        float moved = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        this.walkDistO = this.walkDist;
        // the arm and leg swing goes through one cycle every two blocks
        this.walkDist += moved * 6.5F;
        this.moveSpeedO = this.moveSpeed;
        this.moveSpeed += (Math.min(1.0F, moved * 5.0F) - this.moveSpeed) * 0.4F;
        BlockPos below = this.blockPos().down();
        this.hovering = this.world.getBlockState(below).getCollisionBoundingBox(this.world, below) == null;
        float lookYaw = 0.0F;
        float lookPitch = 0.0F;
        EntityPlayer near = this.world.getClosestPlayerToEntity(this, 6.0);
        if (near != null && !near.isSpectator()) {
            double lx = near.posX - this.posX;
            double lz = near.posZ - this.posZ;
            double ly = near.posY + near.getEyeHeight() - (this.posY + 0.6);
            float yaw = (float) (MathHelper.atan2(lz, lx) * (180.0 / Math.PI)) - 90.0F;
            lookYaw = MathHelper.clamp(MathHelper.wrapDegrees(yaw - this.rotationYaw), -85.0F, 85.0F);
            lookPitch = MathHelper.clamp((float) -(MathHelper.atan2(ly, Math.sqrt(lx * lx + lz * lz)) * (180.0 / Math.PI)), -40.0F, 40.0F);
        }
        this.headYawO = this.headYaw;
        this.headPitchO = this.headPitch;
        this.headYaw += MathHelper.clamp(MathHelper.wrapDegrees(lookYaw - this.headYaw), -12.0F, 12.0F);
        this.headPitch += MathHelper.clamp(lookPitch - this.headPitch, -8.0F, 8.0F);
        int action = this.dataManager.get(ACTION);
        if (this.seenAction == -1) {
            this.seenAction = action;
        } else if (action != this.seenAction) {
            this.seenAction = action;
            this.animKind = action >>> 24;
            this.animStart = this.ticksExisted;
        }
    }

    private void animate(int kind) {
        this.actions = (this.actions + 1) & 0xFFFFFF;
        this.dataManager.set(ACTION, (kind << 24) | this.actions);
    }

    /** the arm swing that goes with getting something done */
    public void swing() {
        this.animate(ANIM_SWING);
    }

    /** Education's shrug when an action can't be done */
    public void shrug() {
        this.animate(ANIM_SHRUG);
    }

    // ---------------------------------------------------------------- directions

    /** forward / back / left / right turn with the Agent; up and down don't */
    public EnumFacing toWorld(AgentDirection direction) {
        EnumFacing f = this.facing();
        switch (direction) {
            case FORWARD:
                return f;
            case BACK:
                return f.getOpposite();
            case LEFT:
                return f.rotateYCCW();
            case RIGHT:
                return f.rotateY();
            case UP:
                return EnumFacing.UP;
            default:
                return EnumFacing.DOWN;
        }
    }

    public BlockPos target(AgentDirection direction) {
        return this.blockPos().offset(this.toWorld(direction));
    }

    private boolean inWorld(BlockPos pos) {
        return pos.getY() >= 0 && pos.getY() < this.world.getHeight() && this.world.getWorldBorder().contains(pos);
    }

    /** the Agent builds and digs for its owner, so it can only change blocks its owner could */
    private boolean mayChange(BlockPos pos) {
        EntityPlayerMP owner = this.ownerPlayer();
        if (owner == null || !this.inWorld(pos) || !owner.capabilities.allowEdit) return false;
        if (!this.world.isBlockModifiable(owner, pos)) return false;
        return EduPermissions.canBuild(this.world, owner, pos);
    }

    private boolean passable(BlockPos pos) {
        return this.world.getBlockState(pos).getCollisionBoundingBox(this.world, pos) == null;
    }

    /** the Agent's hands: a stand-in player where the Agent is, facing its way */
    private FakePlayer hands(EnumFacing toward) {
        FakePlayer fake = FakePlayerFactory.get((WorldServer) this.world, HANDS);
        float pitch = toward == EnumFacing.UP ? -90.0F : toward == EnumFacing.DOWN ? 90.0F : 0.0F;
        fake.setLocationAndAngles(this.posX, this.posY, this.posZ, this.facing().getHorizontalAngle(), pitch);
        fake.rotationYawHead = fake.rotationYaw;
        return fake;
    }

    // ---------------------------------------------------------------- actions (server)

    public boolean move(AgentDirection direction) {
        BlockPos to = this.target(direction);
        if (!this.inWorld(to) || !this.passable(to)) return false;
        EntityPlayerMP owner = this.ownerPlayer();
        boolean builder = owner != null && EduPermissions.isWorldBuilder(owner);
        if (!builder && EduPermissions.isBorderColumn(this.world, to.getX(), to.getZ())) return false;
        this.setPosition(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        Agents.moved(this);
        return true;
    }

    public void turn(boolean right) {
        this.face(right ? this.facing().rotateY() : this.facing().rotateYCCW());
    }

    public boolean destroy(AgentDirection direction) {
        BlockPos pos = this.target(direction);
        IBlockState state = this.world.getBlockState(pos);
        // it digs out anything a player could (not bedrock, barriers or command blocks), but never the permission blocks
        if (state.getBlock().isAir(state, this.world, pos) || state.getBlock() instanceof BlockLiquid) return false;
        if (EduPermissions.isPermissionBlock(state.getBlock()) || state.getBlockHardness(this.world, pos) < 0.0F) return false;
        if (!this.mayChange(pos)) return false;
        // drops what mining it with the right tool would
        this.world.destroyBlock(pos, true);
        this.swing();
        return true;
    }

    /** places the block in this slot (0-26) */
    public boolean place(int slot, AgentDirection direction) {
        if (slot < 0 || slot >= SLOTS) return false;
        ItemStack stack = this.inventory.getStackInSlot(slot);
        if (!(stack.getItem() instanceof ItemBlock)) return false;
        ItemBlock item = (ItemBlock) stack.getItem();
        Block block = item.getBlock();
        BlockPos pos = this.target(direction);
        if (!this.mayChange(pos) || !this.world.getBlockState(pos).getBlock().isReplaceable(this.world, pos)) return false;
        // like a player, only a World Builder's Agent can place Allow, Deny and Border blocks
        EntityPlayerMP owner = this.ownerPlayer();
        if (EduPermissions.isPermissionBlock(block) && EduRules.enabled(this.world)
            && (owner == null || !EduPermissions.isWorldBuilder(owner))) return false;
        EnumFacing toward = this.toWorld(direction);
        EnumFacing side = toward.getOpposite();
        FakePlayer fake = this.hands(toward);
        if (!this.world.mayPlace(block, pos, false, side, fake)) return false;
        fake.setHeldItem(EnumHand.MAIN_HAND, stack);
        int meta = item.getMetadata(stack.getMetadata());
        IBlockState state = block.getStateForPlacement(this.world, pos, side, 0.5F, 0.5F, 0.5F, meta, fake, EnumHand.MAIN_HAND);
        boolean placed = item.placeBlockAt(stack, fake, this.world, pos, side, 0.5F, 0.5F, 0.5F, state);
        fake.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        if (!placed) return false;
        IBlockState now = this.world.getBlockState(pos);
        net.minecraft.block.SoundType sound = now.getBlock().getSoundType(now, this.world, pos, fake);
        this.world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        stack.shrink(1);
        this.inventory.markDirty();
        this.swing();
        return true;
    }

    /** uses the block there the way its player would by right-clicking it (doors, trapdoors, buttons, levers...) */
    public boolean interactWith(AgentDirection direction) {
        BlockPos pos = this.target(direction);
        EntityPlayerMP owner = this.ownerPlayer();
        if (owner == null || !this.inWorld(pos) || !this.world.isBlockModifiable(owner, pos)) return false;
        IBlockState state = this.world.getBlockState(pos);
        if (state.getBlock().isAir(state, this.world, pos)) return false;
        if (!state.getBlock().onBlockActivated(this.world, pos, state, owner, EnumHand.MAIN_HAND, this.toWorld(direction).getOpposite(),
            0.5F, 0.5F, 0.5F)) return false;
        this.swing();
        return true;
    }

    /** turns grass or dirt into farmland (and coarse dirt into dirt), like using a hoe */
    public boolean till(AgentDirection direction) {
        BlockPos pos = this.target(direction);
        IBlockState state = this.world.getBlockState(pos);
        if (!this.mayChange(pos)) return false;
        IBlockState result = null;
        boolean airAbove = this.world.isAirBlock(pos.up());
        Block block = state.getBlock();
        if (block == Blocks.DIRT) {
            BlockDirt.DirtType type = state.getValue(BlockDirt.VARIANT);
            if (type == BlockDirt.DirtType.DIRT && airAbove) result = Blocks.FARMLAND.getDefaultState();
            else if (type == BlockDirt.DirtType.COARSE_DIRT) result = Blocks.DIRT.getDefaultState();
        } else if ((block == Blocks.GRASS || block == Blocks.GRASS_PATH) && airAbove) {
            result = Blocks.FARMLAND.getDefaultState();
        }
        if (result == null) return false;
        this.world.setBlockState(pos, result, 11);
        this.world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
        this.swing();
        return true;
    }

    public boolean attack(AgentDirection direction) {
        EntityPlayerMP owner = this.ownerPlayer();
        List<Entity> targets = this.world.getEntitiesInAABBexcluding(this, new AxisAlignedBB(this.target(direction)),
            e -> e instanceof EntityLivingBase && e.isEntityAlive() && e != owner && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()));
        this.swing();
        if (targets.isEmpty()) return false;
        DamageSource source = owner != null ? DamageSource.causePlayerDamage(owner) : DamageSource.GENERIC;
        return targets.get(0).attackEntityFrom(source, ATTACK_DAMAGE);
    }

    /** picks up the dropped items next to the Agent (all of them, or just this item) */
    public boolean collect(Item only) {
        boolean any = false;
        for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class, this.getEntityBoundingBox().grow(1.0),
            e -> !e.isDead && !e.getItem().isEmpty() && (only == null || e.getItem().getItem() == only))) {
            ItemStack before = item.getItem();
            ItemStack rest = this.inventory.addItem(before.copy());
            if (rest.getCount() == before.getCount()) continue;
            any = true;
            if (rest.isEmpty()) item.setDead();
            else item.setItem(rest);
        }
        if (any) this.world.playSound(null, this.posX, this.posY, this.posZ, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.2F, 1.4F);
        return any;
    }

    /** drops up to {@code count} items from this slot (0-26) one block away */
    public boolean drop(int slot, int count, AgentDirection direction) {
        if (slot < 0 || slot >= SLOTS) return false;
        ItemStack taken = this.inventory.decrStackSize(slot, count);
        if (taken.isEmpty()) return false;
        this.spawnDrop(taken, direction);
        this.swing();
        return true;
    }

    public boolean dropAll(AgentDirection direction) {
        boolean any = false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = this.inventory.removeStackFromSlot(i);
            if (stack.isEmpty()) continue;
            this.spawnDrop(stack, direction);
            any = true;
        }
        if (any) {
            this.inventory.markDirty();
            this.swing();
        }
        return any;
    }

    private void spawnDrop(ItemStack stack, AgentDirection direction) {
        BlockPos t = this.target(direction);
        EntityItem item = new EntityItem(this.world, t.getX() + 0.5, t.getY() + 0.25, t.getZ() + 0.5, stack);
        item.motionX = 0.0;
        item.motionY = 0.1;
        item.motionZ = 0.0;
        item.setDefaultPickupDelay();
        this.world.spawnEntity(item);
    }

    /** is there a block in the way (one you can't walk through)? */
    public boolean detect(AgentDirection direction) {
        return !this.passable(this.target(direction));
    }

    /** is there a redstone signal at that block (powering it, or coming from it)? */
    public boolean detectRedstone(AgentDirection direction) {
        BlockPos pos = this.target(direction);
        if (this.world.isBlockPowered(pos)) return true;
        IBlockState state = this.world.getBlockState(pos);
        if (!state.canProvidePower()) return false;
        for (EnumFacing d : EnumFacing.values()) {
            if (state.getWeakPower(this.world, pos, d) > 0) return true;
        }
        return false;
    }

    /** the name of the block there, the way Education gives it (no "minecraft:" in front) */
    public String inspect(AgentDirection direction) {
        return shortId(String.valueOf(this.world.getBlockState(this.target(direction)).getBlock().getRegistryName()));
    }

    /** the block's data value, like Education's */
    public String inspectData(AgentDirection direction) {
        IBlockState state = this.world.getBlockState(this.target(direction));
        return Integer.toString(state.getBlock().getMetaFromState(state));
    }

    public static String shortId(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    /** moves up to {@code count} items from one slot to another (0-26); only onto the same item or an empty slot */
    public boolean transfer(int from, int count, int to) {
        if (from == to || from < 0 || to < 0 || from >= SLOTS || to >= SLOTS) return false;
        ItemStack src = this.inventory.getStackInSlot(from);
        if (src.isEmpty()) return false;
        ItemStack dst = this.inventory.getStackInSlot(to);
        int n = Math.min(count, src.getCount());
        if (dst.isEmpty()) {
            this.inventory.setInventorySlotContents(to, src.splitStack(n));
        } else if (ItemStack.areItemsEqual(src, dst) && ItemStack.areItemStackTagsEqual(src, dst)) {
            n = Math.min(n, dst.getMaxStackSize() - dst.getCount());
            if (n <= 0) return false;
            dst.grow(n);
            src.shrink(n);
        } else {
            return false;
        }
        this.inventory.markDirty();
        return true;
    }

    // ---------------------------------------------------------------- the entity itself

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.world.isRemote) return true;
        if (!(player instanceof EntityPlayerMP)) return false;
        if (!EduRules.enabled(this.world)) {
            EduRules.tellDisabled((EntityPlayerMP) player);
            return false;
        }
        // like Education's, only the Agent's own player can open its inventory
        if (!this.isOwner(player)) return false;
        player.displayGUIChest(this.inventory);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean isEntityInvulnerable(DamageSource source) {
        return source != DamageSource.OUT_OF_WORLD;
    }

    /** removed by /kill: its things are left behind rather than lost */
    @Override
    public void onKillCommand() {
        if (!this.world.isRemote) InventoryHelper.dropInventoryItems(this.world, this.blockPos(), this.inventory);
        this.setDead();
    }

    @Override
    public void setDead() {
        if (!this.world.isRemote && !this.changingDimension && !this.isDead) Agents.forget(this);
        super.setDead();
    }

    @Override
    public boolean isImmuneToExplosions() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(EduItems.AGENT_SPAWN_EGG);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        this.ownerName = tag.getString("OwnerName");
        this.inventory.clear();
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound t = items.getCompoundTagAt(i);
            int slot = t.getByte("Slot") & 255;
            if (slot < SLOTS) this.inventory.setInventorySlotContents(slot, new ItemStack(t));
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (this.owner != null) tag.setUniqueId("Owner", this.owner);
        tag.setString("OwnerName", this.ownerName);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = this.inventory.getStackInSlot(i);
            if (s.isEmpty()) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setByte("Slot", (byte) i);
            s.writeToNBT(t);
            items.appendTag(t);
        }
        tag.setTag("Items", items);
    }

    /** through a portal (or teleported): the copy in the other dimension carries on, so its player keeps it */
    @Override
    public Entity changeDimension(int dimension, net.minecraftforge.common.util.ITeleporter teleporter) {
        boolean was = this.changingDimension;
        this.changingDimension = true;
        try {
            return super.changeDimension(dimension, teleporter);
        } finally {
            this.changingDimension = was;
        }
    }
}
