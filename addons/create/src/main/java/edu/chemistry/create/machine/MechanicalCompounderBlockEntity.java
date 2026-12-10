package edu.chemistry.create.machine;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import edu.chemistry.data.Chemistry;
import java.util.List;
import java.util.Map;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Mechanical Compounder: the Compound Creator, run by Create. The compound to make goes in the filter slot on top.
 * It only takes the elements that compound needs, each into a slot of its own (so one element can't crowd out the
 * others), and makes one compound each time it holds a full recipe's worth.
 */
public class MechanicalCompounderBlockEntity extends ChemistryMachineBlockEntity {
    public FilteringBehaviour filtering;

    public MechanicalCompounderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 9);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        filtering = new FilteringBehaviour(this, new TopSlot()).withCallback(stack -> sendData());
        behaviours.add(filtering);
        super.addBehaviours(behaviours);
    }

    /** The compound it's set to make, or null. */
    public Item target() {
        ItemStack filter = filtering == null ? ItemStack.EMPTY : filtering.getFilter();
        return filter.isEmpty() ? null : filter.getItem();
    }

    /** What the compound in the filter needs, or null if there's none or the Compound Creator can't make it. */
    public Map<Integer, Integer> recipe() {
        Item target = target();
        return target == null ? null : CompounderRecipes.recipeFor(target);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        Map<Integer, Integer> recipe = recipe();
        int z = Chemistry.atomicNumber(stack);
        if (recipe == null || !recipe.containsKey(z)) return false;
        // each element keeps to one slot: the one it's in already, or an empty one if it isn't in any
        ItemStack here = inputInv.getStackInSlot(slot);
        if (!here.isEmpty()) return ItemStack.isSameItemSameComponents(here, stack);
        for (int i = 0; i < inputInv.getSlots(); i++) {
            if (ItemStack.isSameItemSameComponents(inputInv.getStackInSlot(i), stack)) return false;
        }
        return true;
    }

    private int count(int z) {
        int n = 0;
        for (int i = 0; i < inputInv.getSlots(); i++) {
            ItemStack stack = inputInv.getStackInSlot(i);
            if (Chemistry.atomicNumber(stack) == z) n += stack.getCount();
        }
        return n;
    }

    @Override
    protected boolean canProcess() {
        Map<Integer, Integer> recipe = recipe();
        if (recipe == null) return false;
        for (Map.Entry<Integer, Integer> e : recipe.entrySet()) {
            if (count(e.getKey()) < e.getValue()) return false;
        }
        return outputsFit(List.of(new ItemStack(target())));
    }

    @Override
    protected void process() {
        Map<Integer, Integer> recipe = recipe();
        for (Map.Entry<Integer, Integer> e : recipe.entrySet()) {
            int left = e.getValue();
            for (int i = 0; i < inputInv.getSlots() && left > 0; i++) {
                ItemStack stack = inputInv.getStackInSlot(i);
                if (Chemistry.atomicNumber(stack) != e.getKey()) continue;
                int n = Math.min(left, stack.getCount());
                inputInv.extractItem(i, n, false);
                left -= n;
            }
        }
        output(List.of(new ItemStack(target())));
        setChanged();
    }

    @Override
    protected void spawnParticles() {
        if (level.random.nextInt(4) != 0) return;
        Vec3 pos = VecHelper.offsetRandomly(VecHelper.getCenterOf(worldPosition), level.random, 0.4f);
        level.addParticle(ParticleTypes.EFFECT, pos.x, worldPosition.getY() + 1.05, pos.z, 0, 0.02, 0);
    }

    /** The filter slot, in the middle of the top. */
    private static class TopSlot extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 8, 15.5f);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction == Direction.UP;
        }
    }
}
