package edu.chemistry.menu;

import edu.chemistry.data.Chemistry;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduSounds;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Breaks one item into the elements it is made of. The outputs are a preview until you take one; then one input item is
 * used up and the input is locked until every output has been taken.
 */
public class MaterialReducerMenu extends EduMenu {
    // Bedrock layout: input on top, then 5 outputs and a staggered row of 4 below
    public static final int INPUT_X = 95;
    public static final int INPUT_Y = 19;
    public static final int INV_X = 23;
    public static final int INV_Y = 111;
    private static final int COMMITTED = 0;
    private static final int UNKNOWN = 1;

    public static int outputX(int i) {
        return i < 5 ? 43 + i * 26 : 56 + (i - 5) * 26;
    }

    public static int outputY(int i) {
        return i < 5 ? 54 : 79;
    }

    private final InventoryBasic input = new InventoryBasic("input", false, 1);
    private final InventoryBasic outputs = new InventoryBasic("outputs", false, 9);
    private boolean updating;

    public MaterialReducerMenu(EntityPlayer player, World world, BlockPos pos) {
        super(player, world, pos, EduBlocks.MATERIAL_REDUCER, 2);
        this.input.addInventoryChangeListener(this::onCraftMatrixChanged);
        this.addSlotToContainer(new Slot(this.input, 0, INPUT_X, INPUT_Y) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return !MaterialReducerMenu.this.isLocked();
            }

            @Override
            public boolean canTakeStack(EntityPlayer p) {
                return !MaterialReducerMenu.this.isLocked();
            }
        });
        for (int i = 0; i < 9; i++) {
            this.addSlotToContainer(new Slot(this.outputs, i, outputX(i), outputY(i)) {
                @Override
                public boolean isItemValid(ItemStack stack) {
                    return false;
                }

                @Override
                public ItemStack onTake(EntityPlayer p, ItemStack stack) {
                    MaterialReducerMenu.this.onOutputTaken();
                    return super.onTake(p, stack);
                }
            });
        }
        this.addPlayerInventory(player.inventory, INV_X, INV_Y);
    }

    public boolean isLocked() {
        return this.get(COMMITTED) != 0;
    }

    public boolean isUnknown() {
        return this.get(UNKNOWN) != 0;
    }

    @Override
    public void onCraftMatrixChanged(IInventory inv) {
        if (inv == this.input && !this.updating && !this.isClient() && !this.isLocked()) this.preview();
    }

    private void preview() {
        this.updating = true;
        this.outputs.clear();
        ItemStack in = this.input.getStackInSlot(0);
        List<ItemStack> result = Chemistry.reduce(in);
        for (int i = 0; i < result.size() && i < 9; i++) this.outputs.setInventorySlotContents(i, result.get(i));
        this.set(UNKNOWN, !in.isEmpty() && result.isEmpty() ? 1 : 0);
        this.updating = false;
        this.detectAndSendChanges();
    }

    private void onOutputTaken() {
        if (this.isClient()) return;
        if (!this.isLocked()) {
            // first output taken: the input item is used up
            this.updating = true;
            this.input.decrStackSize(0, 1);
            this.updating = false;
            this.set(COMMITTED, 1);
            if (this.pos != null) this.world.playSound(null, this.pos, EduSounds.LAB_FIZZ, SoundCategory.BLOCKS, 0.6F, 1.2F);
        }
        boolean empty = true;
        for (int i = 0; i < 9; i++) if (!this.outputs.getStackInSlot(i).isEmpty()) empty = false;
        if (empty) {
            this.set(COMMITTED, 0);
            this.preview();
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index >= 1 && index <= 9) {
            if (!this.mergeItemStack(stack, 10, 46, true)) return ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                this.giveBack(stack.copy());
                stack.setCount(0);
            }
            slot.onSlotChanged();
            slot.onTake(player, original);
            return ItemStack.EMPTY;
        } else if (index == 0) {
            if (this.isLocked() || !this.mergeItemStack(stack, 10, 46, false)) return ItemStack.EMPTY;
        } else {
            if (this.isLocked() || !this.mergeItemStack(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!this.isLocked()) this.outputs.clear();
        if (!this.isClient()) {
            this.clearContainer(player, this.world, this.input);
            this.clearContainer(player, this.world, this.outputs);
        }
    }
}
