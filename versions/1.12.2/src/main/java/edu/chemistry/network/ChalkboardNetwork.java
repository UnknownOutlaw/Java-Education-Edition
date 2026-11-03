package edu.chemistry.network;

import edu.chemistry.EduRules;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.block.ChalkboardTile;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/** A chalkboard's new text and lock, sent by the editor. */
public final class ChalkboardNetwork {
    public static final String EDIT = "chalkboard";

    public static NBTTagCompound edit(BlockPos pos, String text, boolean locked) {
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("pos", pos.toLong());
        t.setString("text", text);
        t.setBoolean("locked", locked);
        return t;
    }

    public static void register() {
        EduNetwork.onServer(EDIT, ChalkboardNetwork::handle);
    }

    private static void handle(EntityPlayerMP player, NBTTagCompound t) {
        BlockPos pos = BlockPos.fromLong(t.getLong("pos"));
        ChalkboardTile be = ChalkboardBlock.entity(player.world, pos);
        if (be == null || !EduRules.enabled(player.world)) return;
        if (player.getDistanceSq(pos) > 64.0) return;
        boolean builder = ChalkboardBlock.isWorldBuilder(player);
        if (be.isLocked() && !builder) {
            TextComponentTranslation text = new TextComponentTranslation("message.edu.chalkboard_locked");
            text.getStyle().setColor(TextFormatting.RED);
            player.sendStatusMessage(text, true);
            return;
        }
        be.update(t.getString("text"), builder ? t.getBoolean("locked") : be.isLocked());
    }

    private ChalkboardNetwork() {
    }
}
