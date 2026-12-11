package edu.chemistry.item;

import edu.chemistry.EduRules;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** The Education Edition guide book (opens the book) and the portfolio (opens the book of pictures you've taken). */
public class SimpleUseItem extends Item {
    private final boolean guide;

    public SimpleUseItem(boolean guide) {
        this.guide = guide;
        if (guide) this.setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote && EduRules.clientEnabled) {
            if (this.guide) EduHooks.openGuide.run();
            else EduHooks.openPortfolio.run();
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }
}
