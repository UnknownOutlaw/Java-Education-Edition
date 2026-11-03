package edu.chemistry.menu;

import edu.chemistry.data.LabReactions;
import edu.chemistry.recipe.StationPlacement;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Put up to nine ingredients on the table and press Combine. Products pop out of the top of the table. */
public class LabTableMenu extends EduMenu {
    // Bedrock layout: a single row of nine ingredient slots under the beaker, flask and jar
    public static final int GRID_X = 8;
    public static final int GRID_Y = 68;
    public static final int BUTTON_COMBINE = 0;

    public final InventoryBasic grid = new InventoryBasic("grid", false, 9);

    public LabTableMenu(EntityPlayer player, World world, BlockPos pos) {
        super(player, world, pos, EduBlocks.LAB_TABLE, 0);
        for (int col = 0; col < 9; col++) this.addSlotToContainer(new Slot(this.grid, col, GRID_X + col * 18, GRID_Y));
        this.addPlayerInventory(player.inventory, 8, 118);
    }

    public boolean hasIngredients() {
        for (int i = 0; i < 9; i++) if (!this.grid.getStackInSlot(i).isEmpty()) return true;
        return false;
    }

    @Override
    public boolean clickButton(EntityPlayer player, int buttonId) {
        if (StationPlacement.handle(player, buttonId, EduRecipes.LAB, this.grid)) return true;
        if (buttonId != BUTTON_COMBINE || !this.hasIngredients() || !(this.world instanceof WorldServer) || this.pos == null) return false;
        List<ItemStack> items = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) items.add(this.grid.getStackInSlot(i));
        LabReactions.react((WorldServer) this.world, this.pos, player, items);
        for (int i = 0; i < 9; i++) if (this.grid.getStackInSlot(i).isEmpty()) this.grid.setInventorySlotContents(i, ItemStack.EMPTY);
        this.grid.markDirty();
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < 9) {
            if (!this.mergeItemStack(stack, 9, 45, true)) return ItemStack.EMPTY;
        } else if (!this.mergeItemStack(stack, 0, 9, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!this.isClient()) this.clearContainer(player, this.world, this.grid);
    }
}
