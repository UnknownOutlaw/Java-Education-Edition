package edu.chemistry.item;

import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

/** Medicine can only be drunk while you have the effect it cures. */
@SuppressWarnings("deprecation")
public class MedicineItem extends Item {
    private final Potion cures;

    public MedicineItem(Potion cures) {
        this.cures = cures;
        this.setMaxStackSize(1);
    }

    public Potion cures() {
        return this.cures;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!player.isPotionActive(this.cures)) {
            if (!world.isRemote) {
                player.sendStatusMessage(new TextComponentTranslation("message.edu.medicine.not_needed",
                    new TextComponentTranslation(this.cures.getName())), true);
            }
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) entity.removePotionEffect(this.cures);
        world.playSound(null, entity.posX, entity.posY, entity.posZ, SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 0.5F, 1.0F);
        if (entity instanceof EntityPlayerMP) ((EntityPlayerMP) entity).addStat(StatList.getObjectUseStats(this));
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isCreativeMode) return stack;
        stack.shrink(1);
        if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
        if (entity instanceof EntityPlayer && !((EntityPlayer) entity).inventory.addItemStackToInventory(new ItemStack(Items.GLASS_BOTTLE))) {
            ((EntityPlayer) entity).dropItem(new ItemStack(Items.GLASS_BOTTLE), false);
        }
        return stack;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(TextFormatting.BLUE + I18n.translateToLocalFormatted("tooltip.edu.medicine.cures", I18n.translateToLocal(this.cures.getName())));
    }
}
