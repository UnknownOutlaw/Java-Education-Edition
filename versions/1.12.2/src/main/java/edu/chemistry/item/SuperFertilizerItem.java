package edu.chemistry.item;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockStem;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Like bone meal, but a single use fully grows saplings and crops, and spreads flowers over a wider area. */
public class SuperFertilizerItem extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (!(block instanceof IGrowable) || !((IGrowable) block).canGrow(world, pos, state, world.isRemote)) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        Random random = world.rand;
        if (block == Blocks.GRASS) {
            // spread over a wider area than bone meal
            for (BlockPos p : BlockPos.getAllInBox(pos.add(-3, -1, -3), pos.add(3, 1, 3))) {
                IBlockState s = world.getBlockState(p);
                if (s.getBlock() == block && ((IGrowable) block).canGrow(world, p, s, false) && (p.equals(pos) || random.nextInt(3) == 0)) {
                    ((IGrowable) block).grow(world, random, p, s);
                    world.playEvent(2005, p, 0);
                }
            }
        } else {
            // keep growing until it is fully grown (saplings turn into trees, crops reach max age);
            // anything else (flowers, mushrooms, ...) just gets a single bone meal effect
            boolean grows = block instanceof BlockSapling || block instanceof BlockCrops || block instanceof BlockStem || block instanceof BlockCocoa;
            int tries = grows ? 64 : 1;
            for (int i = 0; i < tries; i++) {
                IBlockState s = world.getBlockState(pos);
                if (!(s.getBlock() instanceof IGrowable) || !((IGrowable) s.getBlock()).canGrow(world, pos, s, false)) break;
                ((IGrowable) s.getBlock()).grow(world, random, pos, s);
            }
            world.playEvent(2005, pos, 0);
        }
        ItemStack stack = player.getHeldItem(hand);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
