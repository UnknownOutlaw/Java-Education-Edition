package edu.chemistry.block;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Melts snow layers and ice within 2 blocks (taxicab distance) without giving off light. */
public class HeatBlock extends Block {
    private static final int RANGE = 2;
    private static final int INTERVAL = 20;

    public HeatBlock() {
        super(Material.IRON, MapColor.RED);
        this.setHardness(2.5F);
        this.setResistance(EduBlock.resistance(2.5F));
        this.setSoundType(SoundType.METAL);
        this.setHarvestLevel("pickaxe", 0);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        world.scheduleUpdate(pos, this, INTERVAL);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote) return;
        for (BlockPos p : BlockPos.getAllInBox(pos.add(-RANGE, -RANGE, -RANGE), pos.add(RANGE, RANGE, RANGE))) {
            int d = Math.abs(p.getX() - pos.getX()) + Math.abs(p.getY() - pos.getY()) + Math.abs(p.getZ() - pos.getZ());
            if (d > RANGE) continue;
            Block b = world.getBlockState(p).getBlock();
            if (b == Blocks.SNOW_LAYER) {
                world.setBlockToAir(p);
            } else if (b == Blocks.ICE || b == Blocks.FROSTED_ICE) {
                if (world.provider.doesWaterVaporize()) {
                    world.setBlockToAir(p);
                } else {
                    world.setBlockState(p, Blocks.WATER.getDefaultState());
                    world.neighborChanged(p, Blocks.WATER, p);
                }
            }
        }
        world.scheduleUpdate(pos, this, INTERVAL);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
