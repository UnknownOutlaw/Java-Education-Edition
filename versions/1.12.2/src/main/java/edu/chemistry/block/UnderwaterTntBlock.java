package edu.chemistry.block;

import edu.chemistry.entity.UnderwaterPrimedTnt;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

/** TNT that also destroys blocks when it explodes under water. */
public class UnderwaterTntBlock extends Block {
    public UnderwaterTntBlock() {
        super(Material.TNT, MapColor.CYAN);
        this.setHardness(0.0F);
        this.setSoundType(SoundType.PLANT);
    }

    public static boolean tntExplodes(World world) {
        return true;
    }

    public static boolean prime(World world, BlockPos pos, EntityLivingBase source) {
        if (world.isRemote) return false;
        UnderwaterPrimedTnt tnt = new UnderwaterPrimedTnt(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, source);
        world.spawnEntity(tnt);
        world.playSound(null, tnt.posX, tnt.posY, tnt.posZ, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isBlockPowered(pos) && prime(world, pos, null)) {
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isBlockPowered(pos) && prime(world, pos, null)) {
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void onExplosionDestroy(World world, BlockPos pos, Explosion explosion) {
        if (world.isRemote) return;
        UnderwaterPrimedTnt primed = new UnderwaterPrimedTnt(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
            explosion.getExplosivePlacedBy());
        int fuse = primed.getFuse();
        primed.setFuse(world.rand.nextInt(fuse / 4) + fuse / 8);
        world.spawnEntity(primed);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() != Items.FLINT_AND_STEEL && stack.getItem() != Items.FIRE_CHARGE) {
            return super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
        }
        if (prime(world, pos, player)) {
            world.setBlockState(pos, net.minecraft.init.Blocks.AIR.getDefaultState(), 11);
            Item item = stack.getItem();
            if (item == Items.FLINT_AND_STEEL) {
                stack.damageItem(1, player);
            } else if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
            }
            player.addStat(StatList.getObjectUseStats(item));
        }
        return true;
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!world.isRemote && entity instanceof EntityArrow) {
            EntityArrow arrow = (EntityArrow) entity;
            if (arrow.isBurning()) {
                Entity shooter = arrow.shootingEntity;
                if (prime(world, pos, shooter instanceof EntityLivingBase ? (EntityLivingBase) shooter : null)) {
                    world.setBlockToAir(pos);
                }
            }
        }
    }

    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }
}
