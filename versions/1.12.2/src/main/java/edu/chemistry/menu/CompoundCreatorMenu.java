package edu.chemistry.menu;

import edu.chemistry.data.Chemistry;
import edu.chemistry.recipe.StationPlacement;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduRecipes;
import edu.chemistry.registry.EduSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Combine elements in a 3x3 grid to make a compound. The grid is shapeless; the amounts must match the formula. */
public class CompoundCreatorMenu extends EduMenu {
    // Bedrock layout (184 wide): grid on the compound background, connector, output on the right
    public static final int GRID_X = 53;
    public static final int GRID_Y = 25;
    public static final int RESULT_X = 138;
    public static final int RESULT_Y = 45;

    public final InventoryBasic grid = new InventoryBasic("grid", false, 9);
    private final InventoryBasic result = new InventoryBasic("result", false, 1);

    public CompoundCreatorMenu(EntityPlayer player, World world, BlockPos pos) {
        super(player, world, pos, EduBlocks.COMPOUND_CREATOR, 0);
        this.grid.addInventoryChangeListener(inv -> this.onCraftMatrixChanged(inv));
        this.addSlotToContainer(new Slot(this.result, 0, RESULT_X, RESULT_Y) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }

            @Override
            public ItemStack onTake(EntityPlayer p, ItemStack stack) {
                CompoundCreatorMenu.this.consumeGrid();
                if (!p.world.isRemote && CompoundCreatorMenu.this.pos != null) {
                    p.world.playSound(null, CompoundCreatorMenu.this.pos, EduSounds.LAB_PRODUCT, SoundCategory.BLOCKS, 1.0F, 0.6F);
                }
                return super.onTake(p, stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlotToContainer(new Slot(this.grid, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18) {
                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return Chemistry.atomicNumber(stack) > 0;
                    }
                });
            }
        }
        this.addPlayerInventory(player.inventory, 12, 87);
    }

    /** recipe book: put a compound's elements into the grid */
    @Override
    public boolean clickButton(EntityPlayer player, int buttonId) {
        if (StationPlacement.handle(player, buttonId, EduRecipes.COMPOUND, this.grid)) {
            this.onCraftMatrixChanged(this.grid);
            return true;
        }
        return false;
    }

    private List<ItemStack> gridItems() {
        List<ItemStack> list = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) list.add(this.grid.getStackInSlot(i));
        return list;
    }

    @Override
    public void onCraftMatrixChanged(IInventory inv) {
        if (inv == this.grid && !this.isClient()) {
            this.result.setInventorySlotContents(0, Chemistry.compoundFor(this.gridItems()));
            this.detectAndSendChanges();
        }
    }

    private void consumeGrid() {
        for (int i = 0; i < 9; i++) this.grid.removeStackFromSlot(i);
        this.grid.markDirty();
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!this.mergeItemStack(stack, 10, 46, true)) return ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                this.giveBack(stack.copy());
                stack.setCount(0);
            }
            slot.onTake(player, original);
            return ItemStack.EMPTY;
        } else if (index < 10) {
            if (!this.mergeItemStack(stack, 10, 46, false)) return ItemStack.EMPTY;
        } else if (Chemistry.atomicNumber(stack) > 0) {
            if (!this.mergeItemStack(stack, 1, 10, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.result.setInventorySlotContents(0, ItemStack.EMPTY);
        if (!this.isClient()) this.clearContainer(player, this.world, this.grid);
    }
}
