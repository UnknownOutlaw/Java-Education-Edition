package edu.chemistry.item;

import edu.chemistry.entity.IceBombEntity;
import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

/** Thrown like an egg; freezes water in a 3x3x3 area where it lands. */
public class IceBombItem extends Item {
    public IceBombItem() {
        this.setMaxStackSize(16);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_EGG_THROW, SoundCategory.PLAYERS, 0.5F,
            0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        if (!world.isRemote) {
            IceBombEntity bomb = new IceBombEntity(world, player);
            bomb.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.5F, 1.0F);
            world.spawnEntity(bomb);
        }
        player.getCooldownTracker().setCooldown(this, 20);
        player.addStat(StatList.getObjectUseStats(this));
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    /** dispensers throw them too */
    public static void registerDispenser(Item item) {
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(item, new BehaviorProjectileDispense() {
            @Override
            protected IProjectile getProjectileEntity(World world, IPosition position, ItemStack stack) {
                return new IceBombEntity(world, position.getX(), position.getY(), position.getZ());
            }
        });
    }
}
