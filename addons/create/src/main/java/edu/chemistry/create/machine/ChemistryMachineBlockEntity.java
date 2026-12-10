package edu.chemistry.create.machine;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * What the Mechanical Reducer and Mechanical Compounder share, built like Create's Millstone: items go into the input
 * slots (from funnels, chutes, belts, hoppers or dropped on top, from whichever sides the machine allows), and while the machine turns it works through them
 * and puts what it makes in nine output slots for funnels and chutes to take out.
 */
public abstract class ChemistryMachineBlockEntity extends KineticBlockEntity implements Clearable {
    /** ticks one job takes at 16 RPM; faster is quicker, like the Millstone */
    public static final int PROCESSING_TIME = 100;

    public final ItemStackHandler inputInv;
    public final ItemStackHandler outputInv;
    public final IItemHandler capability;
    /** What a side that can't put things in sees: the outputs, to take out. */
    private final IItemHandler outputsOnly;
    public int timer;

    protected ChemistryMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int inputSlots) {
        super(type, pos, state);
        this.inputInv = new ItemStackHandler(inputSlots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                // the client draws what's inside (the Reducer shows it behind its glass)
                if (level != null && !level.isClientSide) sendData();
            }
        };
        this.outputInv = new ItemStackHandler(9) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        this.capability = new MachineInventory();
        this.outputsOnly = new OutputsOnly();
    }

    /** Can this go into the input slot? */
    protected abstract boolean accepts(int slot, ItemStack stack);

    /** Is there a job ready to do, with room for what it makes? */
    protected abstract boolean canProcess();

    /** Does one job: uses up its inputs and puts its results in the output slots. */
    protected abstract void process();

    /** Can things be put in from this side? (null: from inside the game's own code, which always can.) */
    protected boolean canInsertFrom(@Nullable Direction side) {
        return true;
    }

    /** The inventory funnels, chutes, belts and hoppers see from a side: all of it, or only the outputs. */
    public IItemHandler capabilityFor(@Nullable Direction side) {
        return canInsertFrom(side) ? capability : outputsOnly;
    }

    /** Particles while it works, on the client. */
    protected void spawnParticles() {
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this).onlyInsertWhen(this::canInsertFrom));
        super.addBehaviours(behaviours);
    }

    @Override
    public void tick() {
        super.tick();
        if (getSpeed() == 0) return;

        if (timer > 0) {
            timer -= getProcessingSpeed();
            if (level.isClientSide) {
                spawnParticles();
                return;
            }
            if (timer <= 0) {
                timer = 0;
                if (canProcess()) process();
                sendData();
            }
            return;
        }

        if (!level.isClientSide && canProcess()) {
            timer = PROCESSING_TIME;
            sendData();
        }
    }

    public int getProcessingSpeed() {
        return Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 512);
    }

    /** Would all of these fit in the output slots? */
    protected boolean outputsFit(List<ItemStack> stacks) {
        ItemStackHandler test = new ItemStackHandler(outputInv.getSlots());
        for (int i = 0; i < outputInv.getSlots(); i++) test.setStackInSlot(i, outputInv.getStackInSlot(i).copy());
        for (ItemStack stack : stacks) {
            if (!ItemHandlerHelper.insertItemStacked(test, stack.copy(), false).isEmpty()) return false;
        }
        return true;
    }

    protected void output(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) ItemHandlerHelper.insertItemStacked(outputInv, stack.copy(), false);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        invalidateCapabilities();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, inputInv);
        ItemHelper.dropContents(level, worldPosition, outputInv);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < inputInv.getSlots(); i++) inputInv.setStackInSlot(i, ItemStack.EMPTY);
        for (int i = 0; i < outputInv.getSlots(); i++) outputInv.setStackInSlot(i, ItemStack.EMPTY);
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Timer", timer);
        tag.put("InputInventory", inputInv.serializeNBT(registries));
        tag.put("OutputInventory", outputInv.serializeNBT(registries));
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        timer = tag.getInt("Timer");
        inputInv.deserializeNBT(registries, tag.getCompound("InputInventory"));
        outputInv.deserializeNBT(registries, tag.getCompound("OutputInventory"));
        super.read(tag, registries, clientPacket);
    }

    /** What funnels, chutes and hoppers see: they can put things into the input slots and take from the outputs. */
    private class MachineInventory extends CombinedInvWrapper {
        MachineInventory() {
            super(inputInv, outputInv);
        }

        private boolean isOutput(int slot) {
            return getHandlerFromIndex(getIndexForSlot(slot)) == outputInv;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !isOutput(slot) && accepts(getSlotFromIndex(slot, getIndexForSlot(slot)), stack)
                && super.isItemValid(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            return super.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!isOutput(slot)) return ItemStack.EMPTY;
            return super.extractItem(slot, amount, simulate);
        }
    }

    private class OutputsOnly extends MachineInventory {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }
    }
}
