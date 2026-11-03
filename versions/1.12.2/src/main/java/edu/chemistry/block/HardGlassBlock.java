package edu.chemistry.block;

import java.util.Random;
import net.minecraft.block.BlockGlass;
import net.minecraft.block.BlockPane;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Hardened glass and its stained colours: as strong as obsidian against explosions, harder to break than glass, and it
 * drops itself. Each colour is its own block, like today's game (the stained ones are drawn see-through).
 */
public final class HardGlassBlock {
    /** hardness 10 and the blast resistance of obsidian (1200) */
    private static void harden(net.minecraft.block.Block block) {
        block.setHardness(10.0F);
        block.setResistance(EduBlock.resistance(1200.0F));
    }

    public static class Glass extends BlockGlass {
        private final boolean stained;

        public Glass(boolean stained, MapColor color) {
            super(Material.GLASS, false);
            this.stained = stained;
            this.setSoundType(SoundType.GLASS);
            harden(this);
            this.mapColor = color;
        }

        private final MapColor mapColor;

        @Override
        public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.mapColor;
        }

        @Override
        public BlockRenderLayer getRenderLayer() {
            return this.stained ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT;
        }

        @Override
        public int quantityDropped(Random random) {
            return 1;
        }

        @Override
        public boolean canCreatureSpawn(IBlockState state, IBlockAccess world, BlockPos pos, EntityLiving.SpawnPlacementType type) {
            return false;
        }

        @Override
        protected boolean canSilkHarvest() {
            return true;
        }
    }

    public static class Pane extends BlockPane {
        private final boolean stained;

        public Pane(boolean stained) {
            super(Material.GLASS, true);
            this.stained = stained;
            this.setSoundType(SoundType.GLASS);
            harden(this);
        }

        @Override
        public BlockRenderLayer getRenderLayer() {
            return this.stained ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT_MIPPED;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random rand, int fortune) {
            return Item.getItemFromBlock(this);
        }

        @Override
        public int quantityDropped(Random random) {
            return 1;
        }
    }

    private HardGlassBlock() {
    }

    static boolean unused(World w) {
        return w == null;
    }
}
