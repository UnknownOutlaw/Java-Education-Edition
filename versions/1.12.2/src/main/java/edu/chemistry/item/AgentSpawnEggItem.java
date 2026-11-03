package edu.chemistry.item;

import edu.chemistry.EduRules;
import edu.chemistry.agent.Agents;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Education's Agent Spawn Egg: puts your Agent where you click, facing away from you. Each player has one Agent, so
 * if you already have one it comes to that spot instead of a second one appearing.
 */
public class AgentSpawnEggItem extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World world, BlockPos clicked, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        if (!(p instanceof EntityPlayerMP) || !(world instanceof WorldServer)) return EnumActionResult.SUCCESS;
        EntityPlayerMP player = (EntityPlayerMP) p;
        if (!EduRules.enabled(world)) {
            EduRules.tellDisabled(player);
            return EnumActionResult.FAIL;
        }
        BlockPos pos = PlaceHelper.spot(world, clicked, face);
        // it faces away from whoever placed it: along the line from the player to the spot (the player's own way when
        // placed right where the player stands)
        double dx = (pos.getX() + 0.5) - player.posX;
        double dz = (pos.getZ() + 0.5) - player.posZ;
        EnumFacing facing = dx * dx + dz * dz < 0.01 ? player.getHorizontalFacing()
            : EnumFacing.fromAngle(MathHelper.atan2(dz, dx) * (180.0 / Math.PI) - 90.0);
        if (!Agents.summon(player, (WorldServer) world, new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), facing)) return EnumActionResult.FAIL;
        if (!player.capabilities.isCreativeMode) player.getHeldItem(hand).shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
