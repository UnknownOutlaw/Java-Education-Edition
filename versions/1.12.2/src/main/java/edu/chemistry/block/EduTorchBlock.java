package edu.chemistry.block;

import java.util.Random;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The coloured torches, and the underwater torch: a torch that keeps burning under water. Minecraft 1.12 has no
 * waterlogged blocks, so the underwater torch takes the place of the water it's put in, and water doesn't wash it away.
 */
public class EduTorchBlock extends BlockTorch {
    /** like a torch, but water can't flow into it */
    private static final Material WATERPROOF = new Material(MapColor.AIR) {
        @Override
        public boolean isSolid() {
            return false;
        }

        @Override
        public boolean blocksLight() {
            return false;
        }

        @Override
        public boolean blocksMovement() {
            return true;
        }
    };

    private final boolean underwater;

    public EduTorchBlock(boolean underwater) {
        this.underwater = underwater;
        this.setHardness(0.0F);
        this.setLightLevel(14.0F / 15.0F);
        this.setSoundType(SoundType.WOOD);
    }

    @Override
    public Material getMaterial(IBlockState state) {
        return this.underwater ? WATERPROOF : super.getMaterial(state);
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    private static boolean nearWater(World world, BlockPos pos) {
        for (EnumFacing f : EnumFacing.values()) {
            if (world.getBlockState(pos.offset(f)).getMaterial() == Material.WATER) return true;
        }
        return false;
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (this.underwater && nearWater(world, pos)) {
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.7;
            double z = pos.getZ() + 0.5;
            EnumFacing facing = state.getValue(FACING);
            if (facing.getAxis().isHorizontal()) {
                EnumFacing back = facing.getOpposite();
                x += 0.27 * back.getXOffset();
                y += 0.22;
                z += 0.27 * back.getZOffset();
            }
            world.spawnParticle(EnumParticleTypes.WATER_BUBBLE, x, y, z, 0.0, 0.04, 0.0);
            world.spawnParticle(EnumParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
            return;
        }
        super.randomDisplayTick(state, world, pos, random);
    }
}
