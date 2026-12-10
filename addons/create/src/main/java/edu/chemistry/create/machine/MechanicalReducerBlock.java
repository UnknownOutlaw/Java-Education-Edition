package edu.chemistry.create.machine;

import edu.chemistry.create.registry.EduCreateBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * The Mechanical Reducer. FACING is its glass wall, turned toward whoever placed it; the funnel intakes are on the two
 * sides either side of it, and those are the only ways in.
 */
public class MechanicalReducerBlock extends ChemistryMachineBlock<MechanicalReducerBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MechanicalReducerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    /** Is this one of the funnel ends? */
    public static boolean isIntake(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return (state == null ? defaultBlockState() : state).setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Class<MechanicalReducerBlockEntity> getBlockEntityClass() {
        return MechanicalReducerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MechanicalReducerBlockEntity> getBlockEntityType() {
        return EduCreateBlocks.MECHANICAL_REDUCER_BE.get();
    }
}
