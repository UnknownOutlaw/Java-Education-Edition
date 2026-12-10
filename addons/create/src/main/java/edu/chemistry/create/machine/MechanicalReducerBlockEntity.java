package edu.chemistry.create.machine;

import edu.chemistry.data.Chemistry;
import java.util.List;
import net.createmod.catnip.math.VecHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Mechanical Reducer: the Material Reducer, run by Create. It takes one item at a time from its input and breaks it
 * into the same elements the Material Reducer gives (Chemistry.reduce), all of them, up to nine stacks. Things go in
 * only through the funnel intakes on its two ends; what it makes can be taken out from any side.
 */
public class MechanicalReducerBlockEntity extends ChemistryMachineBlockEntity {
    public MechanicalReducerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1);
    }

    private static List<ItemStack> reduce(ItemStack stack) {
        return stack.isEmpty() ? List.of() : Chemistry.reduce(stack.copyWithCount(1));
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return !reduce(stack).isEmpty();
    }

    @Override
    protected boolean canInsertFrom(@Nullable Direction side) {
        return side == null || MechanicalReducerBlock.isIntake(getBlockState(), side);
    }

    /** How far through the current item it is, 0 to 1, for the animation behind the glass. */
    public float progress(float partialTicks) {
        if (timer <= 0) return 0;
        float left = timer - (getSpeed() == 0 ? 0 : partialTicks * getProcessingSpeed());
        return 1 - Math.max(0, Math.min(1, left / PROCESSING_TIME));
    }

    @Override
    protected boolean canProcess() {
        List<ItemStack> out = reduce(inputInv.getStackInSlot(0));
        return !out.isEmpty() && outputsFit(out);
    }

    @Override
    protected void process() {
        ItemStack input = inputInv.getStackInSlot(0);
        List<ItemStack> out = reduce(input);
        input.shrink(1);
        inputInv.setStackInSlot(0, input);
        output(out);
        setChanged();
    }

    /** Crumbs of the item flying off the blades, inside the chamber where they show through the glass. */
    @Override
    protected void spawnParticles() {
        ItemStack stack = inputInv.getStackInSlot(0);
        if (stack.isEmpty() || level.random.nextInt(3) != 0) return;
        ItemParticleOption data = new ItemParticleOption(ParticleTypes.ITEM, stack);
        float angle = level.random.nextFloat() * 360;
        Vec3 offset = VecHelper.rotate(new Vec3(0, 0, 0.15f), angle, Axis.Y);
        Vec3 velocity = VecHelper.rotate(offset, getSpeed() > 0 ? 25 : -25, Axis.Y).subtract(offset).scale(0.6)
            .add(0, 0.04, 0);
        Vec3 at = offset.add(Vec3.atLowerCornerOf(worldPosition)).add(0.5, 8.0 / 16, 0.5);
        level.addParticle(data, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
    }
}
