package edu.chemistry.create.machine;

import edu.chemistry.data.ChemData;
import edu.chemistry.item.CompoundItem;
import edu.chemistry.registry.EduItems;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** The Compound Creator's recipes, looked up by what they make. */
public final class CompounderRecipes {
    /**
     * The elements the Compound Creator needs to make one of this item, as atomic number to count (in the recipe's
     * order), or null if the Compound Creator can't make it.
     */
    public static Map<Integer, Integer> recipeFor(Item item) {
        int[] pairs = null;
        if (item instanceof CompoundItem compound) {
            for (int i = 0; i < ChemData.COMPOUND_IDS.length; i++) {
                if (ChemData.COMPOUND_IDS[i].equals(compound.compoundId())) pairs = ChemData.COMPOUND_RECIPES[i];
            }
        } else {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            for (int i = 0; i < ChemData.NATURAL_ITEMS.length; i++) {
                if (ChemData.NATURAL_ITEMS[i].equals(id)) pairs = ChemData.NATURAL_RECIPES[i];
            }
        }
        if (pairs == null || pairs.length == 0) return null;
        Map<Integer, Integer> recipe = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) recipe.merge(pairs[i], pairs[i + 1], Integer::sum);
        return recipe;
    }

    public static Item element(int atomicNumber) {
        return EduItems.ELEMENTS[atomicNumber];
    }

    private CompounderRecipes() {
    }
}
