package edu.chemistry.item;

import edu.chemistry.EduRules;
import edu.chemistry.photo.Photos;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

/** A picture saved out of a portfolio. Use it to look at it; add it to a portfolio with the portfolio's Add Photo. */
public class PhotoItem extends Item {
    public PhotoItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote && EduRules.clientEnabled && Photos.image(stack) != null) EduHooks.viewPhoto.accept(stack);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        String caption = Photos.caption(stack);
        if (!caption.trim().isEmpty()) tooltip.add(TextFormatting.GRAY + caption);
    }
}
