package edu.chemistry;

import edu.chemistry.registry.EduBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Education Edition's building permissions: World Builders build anywhere; everyone else is stopped by Deny blocks (in
 * the whole column above them), let back in by Allow blocks, kept out of Border columns, and (with the Immutable World
 * rule on) can only build above Allow blocks. The highest Allow or Deny under a spot decides, like Bedrock.
 */
public final class EduPermissions {
    /** player tag set by /wb; tags are saved with the player */
    public static final String WORLD_BUILDER_TAG = "edu_world_builder";
    /** whether this client's player is a World Builder (sent by the server) */
    public static volatile boolean clientWorldBuilder;

    public static boolean isWorldBuilder(EntityPlayer player) {
        if (player.world.isRemote) return clientWorldBuilder;
        return player.getTags().contains(WORLD_BUILDER_TAG);
    }

    /**
     * The world's host: the player who owns the singleplayer / LAN world (or, on a dedicated server, an owner-level
     * operator). Only the host can use World Builder commands; players who join the world can't.
     */
    public static boolean isHost(EntityPlayerMP player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        if (!server.isDedicatedServer()) return player.getName().equals(server.getServerOwner());
        return player.canUseCommand(4, "");
    }

    /** who is behind a command: a player who typed it (also through /execute), or null for the console and command blocks */
    public static EntityPlayerMP typedBy(ICommandSender sender) {
        ICommandSender s = sender;
        // /execute wraps the original sender; a player's own command has the player as its sender
        if (s instanceof EntityPlayerMP) return (EntityPlayerMP) s;
        return null;
    }

    public static void tellHostOnly(EntityPlayerMP player) {
        TextComponentTranslation text = new TextComponentTranslation("commands.edu.host_only");
        text.getStyle().setColor(TextFormatting.RED);
        player.sendMessage(text);
    }

    public static boolean isPermissionBlock(Block block) {
        return block == EduBlocks.ALLOW || block == EduBlocks.DENY || block == EduBlocks.BORDER;
    }

    /** Can this player place or break a block at {@code pos}? */
    public static boolean canBuild(World world, EntityPlayer player, BlockPos pos) {
        if (!EduRules.on(world) || isWorldBuilder(player)) return true;
        if (isPermissionBlock(world.getBlockState(pos).getBlock())) return false;
        if (isBorderColumn(world, pos.getX(), pos.getZ())) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(pos);
        for (int y = pos.getY() - 1; y >= 0; y--) {
            p.setY(y);
            Block block = world.getBlockState(p).getBlock();
            if (block == EduBlocks.ALLOW) return true;
            if (block == EduBlocks.DENY) return false;
        }
        return !EduRules.immutable(world);
    }

    public static void tellCantBuild(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            TextComponentTranslation text = new TextComponentTranslation("message.edu.cant_build");
            text.getStyle().setColor(TextFormatting.RED);
            player.sendStatusMessage(text, true);
        }
    }

    /** Is there a Border block anywhere in this column? (Only looks at loaded chunks.) */
    public static boolean isBorderColumn(World world, int x, int z) {
        if (EduBlocks.BORDER == null || !world.isBlockLoaded(new BlockPos(x, 64, z))) return false;
        Chunk chunk = world.getChunk(x >> 4, z >> 4);
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null || section.isEmpty()) continue;
            for (int y = 0; y < 16; y++) {
                IBlockState state = section.get(x & 15, y, z & 15);
                if (state.getBlock() == EduBlocks.BORDER) return true;
            }
        }
        return false;
    }

    private EduPermissions() {
    }
}
