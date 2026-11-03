package edu.chemistry.item;

import edu.chemistry.block.ChalkboardBlock;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A chalkboard is only placed if all of it fits: it grows up and to the right from where you put it (the board, to both sides). */
public class ChalkboardItem extends ItemBlock {
    private final ChalkboardBlock board;

    public ChalkboardItem(ChalkboardBlock block) {
        super(block);
        this.board = block;
        this.setMaxStackSize(16);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
                                float hitZ, IBlockState state) {
        if (!this.board.fits(world, pos, state)) return false;
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state);
    }
}
