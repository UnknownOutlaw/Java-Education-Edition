package edu.chemistry.item;

import edu.chemistry.registry.EduSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Shake it (hold use for 1 second) to make it glow. Durability only drains while it is glowing, then it is used up. */
public class GlowStickItem extends Item {
    /** 100 durability, one point every 2 seconds = 200 seconds of glow */
    private static final int TICKS_PER_DAMAGE = 40;
    /** how long you have to keep shaking it (hold use) before it lights up */
    public static final int SHAKE_TICKS = 20;
    private final EnumDyeColor color;

    public GlowStickItem(EnumDyeColor color) {
        this.color = color;
        this.setMaxStackSize(1);
        this.setMaxDamage(100);
    }

    public EnumDyeColor color() {
        return this.color;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (LitState.isLit(stack)) return new ActionResult<>(EnumActionResult.PASS, stack);
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return LitState.isLit(stack) ? 0 : SHAKE_TICKS;
    }

    /**
     * Not the eating action: 1.12's eating plays the eating sound and drops crumbs, and this isn't food. The client draws
     * it held up and shaken instead (ClientEvents.hand), so only its own sounds play, as on 26.1.2.
     */
    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityLivingBase entity, int remaining) {
        // Bedrock plays the glow stick "crack" (fire.ignite, pitch 0.5-0.7) while it is being activated
        if (!entity.world.isRemote && (SHAKE_TICKS - remaining) % 10 == 0) {
            entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, EduSounds.GLOW_STICK_USE, SoundCategory.PLAYERS, 1.0F,
                0.5F + entity.getRNG().nextFloat() * 0.2F);
        }
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) LitState.setLit(stack, true);
        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isRemote || !LitState.isLit(stack)) return;
        if (world.getTotalWorldTime() % TICKS_PER_DAMAGE == 0) {
            int damage = stack.getItemDamage() + 1;
            if (damage >= stack.getMaxDamage()) {
                stack.setCount(0);
                return;
            }
            stack.setItemDamage(damage);
        }
        EnumHand hand = HandTip.holding(entity, stack);
        if (hand != null && world.getTotalWorldTime() % 4 == 0) {
            HandTip.dust((WorldServer) world, HandTip.of(entity, hand), this.color.getColorValue(), 1, 0.08);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem() || LitState.isLit(oldStack) != LitState.isLit(newStack);
    }
}
