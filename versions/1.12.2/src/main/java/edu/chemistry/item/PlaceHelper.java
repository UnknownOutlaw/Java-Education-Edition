package edu.chemistry.item;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class PlaceHelper {
    /** where something used on a block goes: in the clicked block if you can walk through it (grass, snow...), otherwise next to it */
    static BlockPos spot(World world, BlockPos clicked, EnumFacing face) {
        return world.getBlockState(clicked).getCollisionBoundingBox(world, clicked) == null ? clicked : clicked.offset(face);
    }

    private PlaceHelper() {
    }
}
