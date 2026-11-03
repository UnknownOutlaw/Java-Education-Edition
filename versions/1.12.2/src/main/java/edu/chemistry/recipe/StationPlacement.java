package edu.chemistry.recipe;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Server side of the recipe books: clicking a recipe moves its ingredients from your inventory into the table. */
public final class StationPlacement {
    /** menu button ids from here up mean "place this table's recipe #(id - PLACE_BASE)" (see StationRecipe.all) */
    public static final int PLACE_BASE = 1_000_000;

    /** @return true if the button id was a recipe placement (handled or not) */
    public static boolean handle(EntityPlayer player, int buttonId, StationRecipe.Station station, IInventory grid) {
        if (buttonId < PLACE_BASE) return false;
        if (!(player instanceof EntityPlayerMP)) return true;
        List<StationRecipe> all = StationRecipe.all(station);
        int index = buttonId - PLACE_BASE;
        if (index >= all.size() || !((EntityPlayerMP) player).getRecipeBook().isUnlocked(all.get(index))) return true;
        StationRecipe recipe = all.get(index);
        InventoryPlayer inv = player.inventory;
        // give back what's in the table first
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack s = grid.removeStackFromSlot(i);
            if (!s.isEmpty()) ItemHandlerHelper.giveItemToPlayer(player, s);
        }
        int slot = 0;
        for (ItemStack want : recipe.ingredients()) {
            if (slot >= grid.getSizeInventory()) break;
            int left = want.getCount();
            ItemStack placed = ItemStack.EMPTY;
            for (int i = 0; i < inv.getSizeInventory() && left > 0; i++) {
                ItemStack have = inv.getStackInSlot(i);
                if (have.isEmpty() || !ItemStack.areItemsEqual(have, want) || !ItemStack.areItemStackTagsEqual(have, want)) continue;
                int n = Math.min(left, have.getCount());
                ItemStack moved = have.splitStack(n);
                if (placed.isEmpty()) placed = moved;
                else placed.grow(moved.getCount());
                left -= n;
            }
            if (!placed.isEmpty()) grid.setInventorySlotContents(slot++, placed);
        }
        grid.markDirty();
        inv.markDirty();
        return true;
    }

    private StationPlacement() {
    }
}
