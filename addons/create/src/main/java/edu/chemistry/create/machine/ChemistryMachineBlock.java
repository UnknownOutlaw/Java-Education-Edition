package edu.chemistry.create.machine;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * A Millstone-shaped machine: a casing base, Create's millstone cog turning in the middle, and a cap. It's turned by a
 * shaft from below or a cogwheel beside it, like the Millstone.
 */
public abstract class ChemistryMachineBlock<T extends ChemistryMachineBlockEntity> extends KineticBlock implements IBE<T>, ICogWheel {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(2, 6, 2, 14, 12, 14),
        Block.box(0, 12, 0, 16, 16, 16));

    protected ChemistryMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    /** With an empty hand: take what it made, or the inputs if it hasn't made anything. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        withBlockEntityDo(level, pos, be -> {
            if (!giveToPlayer(be.outputInv, player)) giveToPlayer(be.inputInv, player);
            be.setChanged();
            be.sendData();
        });
        return ItemInteractionResult.SUCCESS;
    }

    private static boolean giveToPlayer(IItemHandlerModifiable inv, Player player) {
        boolean any = false;
        for (int slot = 0; slot < inv.getSlots(); slot++) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            any = true;
            player.getInventory().placeItemBackInInventory(stack);
            inv.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return any;
    }

    /** Items dropped on top go in, as they do on a Millstone, if the machine takes things in from the top. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (entity.level().isClientSide || !(entity instanceof ItemEntity item) || !entity.isAlive()) return;
        T be = null;
        for (BlockPos pos : Iterate.hereAndBelow(entity.blockPosition())) {
            if (be == null) be = getBlockEntity(level, pos);
        }
        if (be == null) return;
        IItemHandler inv = be.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), Direction.UP);
        if (inv == null) return;
        ItemStack left = item.getItem();
        for (int slot = 0; slot < inv.getSlots() && !left.isEmpty(); slot++) left = inv.insertItem(slot, left, false);
        if (left.isEmpty()) item.discard();
        else item.setItem(left);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
