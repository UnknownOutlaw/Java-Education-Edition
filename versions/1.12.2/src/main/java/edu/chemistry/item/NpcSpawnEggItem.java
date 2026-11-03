package edu.chemistry.item;

import edu.chemistry.EduPermissions;
import edu.chemistry.entity.NpcEntity;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

/** Education's NPC spawn egg; like Education, only World Builders can place NPCs. */
public class NpcSpawnEggItem extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        if (!EduPermissions.isWorldBuilder(player)) {
            if (!world.isRemote) {
                TextComponentTranslation text = new TextComponentTranslation("message.edu.npc_needs_wb");
                text.getStyle().setColor(TextFormatting.RED);
                player.sendStatusMessage(text, true);
            }
            return EnumActionResult.FAIL;
        }
        if (world.isRemote) return EnumActionResult.SUCCESS;
        BlockPos pos = PlaceHelper.spot(world, clicked, face);
        NpcEntity npc = new NpcEntity(world);
        npc.setLocationAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.rotationYaw + 180.0F, 0.0F);
        npc.setCustomNameTag("NPC");
        npc.setAlwaysRenderNameTag(true);
        List<String> skins = NpcEntity.skinsInPack(0);
        npc.setSkin(skins.get(world.rand.nextInt(skins.size())));
        world.spawnEntity(npc);
        if (!player.capabilities.isCreativeMode) player.getHeldItem(hand).shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
