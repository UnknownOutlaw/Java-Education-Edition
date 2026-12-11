package edu.chemistry.item;

import edu.chemistry.registry.EduSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Hold use for 2 seconds to light it; it burns for 60 seconds, throwing coloured sparks. Lit sparklers are destroyed if their holder goes under water. */
public class SparklerItem extends Item {
    /** 100 durability over 60 seconds = 1 point every 12 ticks */
    private static final int TICKS_PER_DAMAGE = 12;
    /** how long you hold use before it catches (2 seconds) */
    public static final int LIGHT_TICKS = 40;
    private final int color;

    public SparklerItem(String color) {
        this.setMaxStackSize(1);
        this.setMaxDamage(100);
        switch (color) {
            case "orange":
                this.color = 0xFF8A1C;
                break;
            case "blue":
                this.color = 0x3C64FF;
                break;
            case "red":
                this.color = 0xFF2A2A;
                break;
            case "purple":
                this.color = 0xB23CFF;
                break;
            case "green":
                this.color = 0x3CFF6A;
                break;
            default:
                this.color = 0xFFFFFF;
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (LitState.isLit(stack)) return new ActionResult<>(EnumActionResult.PASS, stack);
        if (player.isInWater()) return new ActionResult<>(EnumActionResult.FAIL, stack);
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return LitState.isLit(stack) ? 0 : LIGHT_TICKS;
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
        // Bedrock's sparkler.use: random.fizz at pitch 2.4-2.6 while it is being lit
        if (!entity.world.isRemote && (LIGHT_TICKS - remaining) % 10 == 0) {
            entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.6F,
                2.4F + entity.getRNG().nextFloat() * 0.2F);
        }
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote && !entity.isInWater()) LitState.setLit(stack, true);
        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isRemote || !LitState.isLit(stack)) return;
        if (entity.isInWater()) {
            world.playSound(null, entity.posX, entity.posY, entity.posZ, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.6F, 1.6F);
            stack.setCount(0);
            return;
        }
        if (world.getTotalWorldTime() % TICKS_PER_DAMAGE == 0) {
            int damage = stack.getItemDamage() + 1;
            if (damage >= stack.getMaxDamage()) {
                stack.setCount(0);
                return;
            }
            stack.setItemDamage(damage);
        }
        EnumHand hand = HandTip.holding(entity, stack);
        if (hand != null) {
            WorldServer server = (WorldServer) world;
            Vec3d tip = HandTip.of(entity, hand);
            HandTip.dust(server, tip, this.color, 3, 0.12);
            if (world.rand.nextInt(3) == 0) {
                server.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, tip.x, tip.y, tip.z, 1, 0.05, 0.05, 0.05, 0.05);
            }
            // the sparkle sound plays every tick while it's held (Bedrock's sparkler.active: volume 0.25, pitch 0.8-1.2)
            world.playSound(null, entity.posX, entity.posY, entity.posZ, EduSounds.SPARKLER_ACTIVE, SoundCategory.PLAYERS, 0.25F,
                0.8F + world.rand.nextFloat() * 0.4F);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem() || LitState.isLit(oldStack) != LitState.isLit(newStack);
    }
}
