package edu.chemistry.item;

import edu.chemistry.EduRules;
import edu.chemistry.entity.TripodCameraEntity;
import edu.chemistry.registry.EduSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Education's camera. Use it in the air to take a picture of what you see (sneak for a close-up); use it on a block to
 * set it up on its tripod, then use the tripod camera to have it take a picture of you.
 */
public class CameraItem extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        // sneaking takes a close-up instead of placing the camera
        if (player.isSneaking()) return EnumActionResult.PASS;
        if (!world.isRemote) {
            BlockPos pos = PlaceHelper.spot(world, clicked, face);
            TripodCameraEntity camera = new TripodCameraEntity(world);
            camera.setLocationAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.rotationYaw + 180.0F, 0.0F);
            world.spawnEntity(camera);
            if (!player.capabilities.isCreativeMode) player.getHeldItem(hand).shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote) {
            if (!EduRules.clientEnabled) return new ActionResult<>(EnumActionResult.FAIL, player.getHeldItem(hand));
            EduHooks.takePicture.accept(player.isSneaking(), player);
        }
        world.playSound(player, player.posX, player.posY, player.posZ, EduSounds.CAMERA_TAKE_PICTURE, SoundCategory.PLAYERS, 1.0F, 1.0F);
        player.getCooldownTracker().setCooldown(this, 10);
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }
}
