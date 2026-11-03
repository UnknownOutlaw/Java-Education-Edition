package edu.chemistry;

import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.item.BalloonItem;
import edu.chemistry.network.EduNetwork;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Forge events standing in for the newer builds' mixins: building permissions (Allow, Deny, Border, World Builder),
 * Border columns' invisible walls, the Education Edition switch (game rule) and telling clients about it, untying
 * balloons and tying them to boats.
 */
public class EduEvents {
    public static final String SYNC = "rules";
    private Boolean lastEnabled;
    private Boolean lastImmutable;

    // ------------------------------------------------------------------ the game rules

    @SubscribeEvent
    public void newWorld(WorldEvent.CreateSpawnPosition event) {
        if (!event.getWorld().isRemote) EduRules.addTo(event.getWorld().getGameRules(), true);
    }

    @SubscribeEvent
    public void worldLoad(WorldEvent.Load event) {
        if (!event.getWorld().isRemote) EduRules.addTo(event.getWorld().getGameRules(), false);
    }

    public static void sync(EntityPlayerMP player) {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("enabled", EduRules.on(player.world));
        t.setBoolean("immutable", EduRules.immutable(player.world));
        t.setBoolean("wb", player.getTags().contains(EduPermissions.WORLD_BUILDER_TAG));
        EduNetwork.toPlayer(player, SYNC, t);
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        sync((EntityPlayerMP) event.player);
        // wakes up the player's Agent
        edu.chemistry.agent.Agents.onJoin((EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) edu.chemistry.agent.Agents.onLeave((EntityPlayerMP) event.player);
    }

    /** a world being opened starts with no Agents waiting and no Code Builder connected */
    public static void reset() {
        edu.chemistry.agent.Agents.reset();
        edu.chemistry.code.CodeConnection.reset();
    }

    // ------------------------------------------------------------------ Code Builder events

    @SubscribeEvent
    public void chat(net.minecraftforge.event.ServerChatEvent event) {
        edu.chemistry.code.CodeEvents.chat(event.getPlayer(), event.getMessage());
    }

    @SubscribeEvent
    public void death(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            edu.chemistry.code.CodeEvents.died((EntityPlayerMP) event.getEntityLiving());
        } else if (event.getSource().getTrueSource() instanceof EntityPlayerMP) {
            edu.chemistry.code.CodeEvents.mobKilled((EntityPlayerMP) event.getSource().getTrueSource(), event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public void arrow(net.minecraftforge.event.entity.player.ArrowLooseEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP && event.hasAmmo()) {
            edu.chemistry.code.CodeEvents.arrowShot((EntityPlayerMP) event.getEntityPlayer(), event.getBow());
        }
    }

    @SubscribeEvent
    public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP) event.player);
    }

    /** /gamerule changes the switch with no event to say so: look twice a second and tell everyone when it changes */
    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) return;
        edu.chemistry.code.CodeConnection.tick(server);
        if (server.getTickCounter() % 10 != 0) return;
        WorldServer overworld = server.getWorld(0);
        if (overworld == null) return;
        boolean enabled = EduRules.on(overworld);
        boolean immutable = EduRules.immutable(overworld);
        if (this.lastEnabled == null || enabled != this.lastEnabled || immutable != this.lastImmutable) {
            boolean first = this.lastEnabled == null;
            this.lastEnabled = enabled;
            this.lastImmutable = immutable;
            if (!first) for (EntityPlayerMP p : server.getPlayerList().getPlayers()) sync(p);
        }
    }

    // ------------------------------------------------------------------ building

    private static void tellChalkboardProtected(EntityPlayer player) {
        if (player.world.isRemote) return;
        TextComponentTranslation text = new TextComponentTranslation("message.edu.chalkboard_protected");
        text.getStyle().setColor(TextFormatting.RED);
        player.sendStatusMessage(text, true);
    }

    /** breaking blocks under a Deny, in a Border column, or breaking permission blocks, needs World Builder */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!EduPermissions.canBuild(event.getWorld(), player, event.getPos())) {
            EduPermissions.tellCantBuild(player);
            event.setCanceled(true);
        } else if (ChalkboardBlock.protectedFrom(event.getWorld(), event.getPos(), player)) {
            tellChalkboardProtected(player);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void breakBlock(BlockEvent.BreakEvent event) {
        EntityPlayer player = event.getPlayer();
        if (player == null) return;
        if (!EduPermissions.canBuild(event.getWorld(), player, event.getPos())) {
            EduPermissions.tellCantBuild(player);
            event.setCanceled(true);
        } else if (ChalkboardBlock.protectedFrom(event.getWorld(), event.getPos(), player)) {
            tellChalkboardProtected(player);
            event.setCanceled(true);
        } else if (player instanceof EntityPlayerMP) {
            edu.chemistry.code.CodeEvents.blockBroken((EntityPlayerMP) player, event.getState());
        }
    }

    private static boolean mayPlace(World world, EntityPlayer player, Block block, BlockPos pos) {
        if (EduPermissions.isPermissionBlock(block)) return EduPermissions.isWorldBuilder(player) || !EduRules.on(world);
        return EduPermissions.canBuild(world, player, pos);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void place(BlockEvent.PlaceEvent event) {
        EntityPlayer player = event.getPlayer();
        if (player == null) return;
        if (!mayPlace(event.getWorld(), player, event.getPlacedBlock().getBlock(), event.getPos())) {
            EduPermissions.tellCantBuild(player);
            event.setCanceled(true);
        } else if (player instanceof EntityPlayerMP) {
            edu.chemistry.code.CodeEvents.blockPlaced((EntityPlayerMP) player, event.getPlacedBlock());
        }
    }

    // ------------------------------------------------------------------ using things

    @SubscribeEvent
    public void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (event.getWorld().isRemote) {
            if (EduRules.isEdu(stack) && !EduRules.clientEnabled) event.setCanceled(true);
            return;
        }
        if (EduRules.isEdu(stack) && !EduRules.enabled(event.getWorld())) {
            EduRules.tellDisabled((EntityPlayerMP) event.getEntityPlayer());
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.FAIL);
            return;
        }
        edu.chemistry.code.CodeEvents.itemInteracted((EntityPlayerMP) event.getEntityPlayer(), stack);
    }

    @SubscribeEvent
    public void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        EntityPlayer player = event.getEntityPlayer();
        ItemStack stack = event.getItemStack();
        IBlockState state = world.getBlockState(event.getPos());
        boolean on = world.isRemote ? EduRules.clientEnabled : EduRules.enabled(world);
        if (!on) {
            if (EduRules.isEdu(stack) || EduRules.isEdu(state.getBlock())) {
                if (player instanceof EntityPlayerMP) EduRules.tellDisabled((EntityPlayerMP) player);
                event.setCanceled(true);
                event.setCancellationResult(EnumActionResult.FAIL);
            }
            return;
        }
        // clicking a fence or wall a balloon is tied to unties the balloon there
        if (BalloonItem.isFenceOrWall(state.getBlock()) && BalloonEntity.untieFrom(world, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            return;
        }
        // placing a block where you can't build (checked here too, so the client doesn't show it placed for a moment)
        if (stack.getItem() instanceof ItemBlock && event.getFace() != null) {
            BlockPos at = state.getBlock().isReplaceable(world, event.getPos()) ? event.getPos() : event.getPos().offset(event.getFace());
            if (!mayPlace(world, player, ((ItemBlock) stack.getItem()).getBlock(), at)) {
                EduPermissions.tellCantBuild(player);
                event.setUseItem(net.minecraftforge.fml.common.eventhandler.Event.Result.DENY);
            }
        }
    }

    /** Bedrock lets you tie a balloon to a boat (it floats away with whoever is in it) */
    @SubscribeEvent
    public void interactEntity(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (event.getTarget() instanceof EntityBoat && stack.getItem() instanceof BalloonItem) {
            EnumActionResult r = ((BalloonItem) stack.getItem()).tryAttach(stack, event.getEntityPlayer(), event.getTarget());
            if (r != EnumActionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(r);
            }
        }
    }

    // ------------------------------------------------------------------ Border columns

    /**
     * Border blocks make an invisible wall that goes all the way up and down their column: players (except World
     * Builders) and mobs (except the ender dragon) can't walk, jump, climb, swim or tunnel through, over or under it.
     */
    @SubscribeEvent
    public void collisions(GetCollisionBoxesEvent event) {
        Entity entity = event.getEntity();
        World world = event.getWorld();
        if (!(entity instanceof EntityLivingBase) || entity instanceof EntityDragon || world == null) return;
        if (entity instanceof EntityPlayer && EduPermissions.isWorldBuilder((EntityPlayer) entity)) return;
        if (world.isRemote ? !EduRules.clientEnabled : !EduRules.enabled(world)) return;
        AxisAlignedBB box = event.getAabb();
        AxisAlignedBB current = entity.getEntityBoundingBox();
        int x0 = (int) Math.floor(box.minX);
        int x1 = (int) Math.floor(box.maxX - 1.0E-7);
        int z0 = (int) Math.floor(box.minZ);
        int z1 = (int) Math.floor(box.maxZ - 1.0E-7);
        if ((x1 - x0 + 1) * (z1 - z0 + 1) > 64) return; // not for huge sweeps
        List<AxisAlignedBB> out = event.getCollisionBoxesList();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                // never trap something that is already standing in the column
                if (current.maxX > x && current.minX < x + 1 && current.maxZ > z && current.minZ < z + 1) continue;
                if (!EduPermissions.isBorderColumn(world, x, z)) continue;
                AxisAlignedBB wall = new AxisAlignedBB(x, box.minY - 2.0, z, x + 1, box.maxY + 2.0, z + 1);
                if (wall.intersects(box)) out.add(wall);
            }
        }
    }
}
