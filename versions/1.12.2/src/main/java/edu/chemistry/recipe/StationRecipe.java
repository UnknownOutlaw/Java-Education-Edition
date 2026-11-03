package edu.chemistry.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * A compound creator or lab table recipe, only used for the recipe books of those two tables (and for unlocking them):
 * the tables themselves still work out what you made from what's in them. Ingredients carry their amounts. They are
 * "dynamic" recipes, so the crafting table's own recipe book leaves them out.
 */
public class StationRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    /** One of the two chemistry tables with a recipe book. */
    public static final class Station {
        public final String name;
        public final Supplier<Item> block;
        /** in a fixed order (by recipe id), the same on the server and the client: the book asks for a recipe by its place here */
        public final List<StationRecipe> recipes = new ArrayList<>();

        public Station(String name, Supplier<Item> block) {
            this.name = name;
            this.block = block;
        }
    }

    private final Station station;
    private final List<ItemStack> ingredients;
    private final ItemStack result;

    public StationRecipe(Station station, List<ItemStack> ingredients, ItemStack result) {
        this.station = station;
        this.ingredients = Collections.unmodifiableList(new ArrayList<>(ingredients));
        this.result = result;
    }

    public static List<StationRecipe> all(Station station) {
        return station.recipes;
    }

    public Station station() {
        return this.station;
    }

    /** each ingredient once, with its amount as the stack size */
    public List<ItemStack> ingredients() {
        return this.ingredients;
    }

    public ItemStack result() {
        return this.result;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return false;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return this.result.copy();
    }

    @Override
    public boolean canFit(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return this.result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (ItemStack s : this.ingredients) list.add(Ingredient.fromStacks(s));
        return list;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }

    @Override
    public String getGroup() {
        return "";
    }
}
