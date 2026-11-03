package edu.chemistry.recipe;

import edu.chemistry.registry.EduItems;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/** Bleach turns dyed leather armour white, keeping everything else about the item (enchantments, wear, name). */
public class BleachRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    /** white dye's colour */
    public static final int WHITE = 0xF9FFFE;

    /** the leather item, if the grid holds exactly one leather item and one bleach */
    private static ItemStack leather(InventoryCrafting inv) {
        ItemStack leather = ItemStack.EMPTY;
        int bleach = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.isEmpty()) continue;
            if (s.getItem() == EduItems.BLEACH) bleach++;
            else if (s.getItem() instanceof ItemArmor && ((ItemArmor) s.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER
                && leather.isEmpty()) leather = s;
            else return ItemStack.EMPTY;
        }
        return bleach == 1 ? leather : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return !leather(inv).isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack in = leather(inv);
        if (in.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = in.copy();
        out.setCount(1);
        ((ItemArmor) out.getItem()).setColor(out, WHITE);
        return out;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(Items.LEATHER_CHESTPLATE);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
