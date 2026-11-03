package edu.chemistry.registry;

import edu.chemistry.EduMod;
import edu.chemistry.data.ChemData;
import edu.chemistry.data.Chemistry;
import edu.chemistry.data.LabReactions;
import edu.chemistry.recipe.BleachRecipe;
import edu.chemistry.recipe.StationRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.registries.IForgeRegistry;

/** The compound creator and lab table recipe books' recipes (made from the chemistry tables), and bleaching leather. */
public final class EduRecipes {
    public static final StationRecipe.Station COMPOUND = new StationRecipe.Station("compound", () -> EduItems.COMPOUND_CREATOR);
    public static final StationRecipe.Station LAB = new StationRecipe.Station("lab_table", () -> EduItems.LAB_TABLE);

    private static List<ItemStack> elements(int[] pairs) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) out.add(new ItemStack(EduItems.ELEMENTS[pairs[i]], pairs[i + 1]));
        return out;
    }

    static void init(IForgeRegistry<IRecipe> registry) {
        if (!COMPOUND.recipes.isEmpty()) return;
        // by recipe id, like the newer game's recipe books
        Map<String, StationRecipe> compound = new TreeMap<>();
        for (int i = 0; i < ChemData.COMPOUND_IDS.length; i++) {
            if (ChemData.COMPOUND_RECIPES[i].length == 0) continue;
            compound.put("compound/" + ChemData.COMPOUND_IDS[i], new StationRecipe(COMPOUND, elements(ChemData.COMPOUND_RECIPES[i]),
                new ItemStack(EduItems.compound(ChemData.COMPOUND_IDS[i]))));
        }
        String[] natural = {"charcoal", "ink_sac", "sugar"};
        for (int i = 0; i < ChemData.NATURAL_ITEMS.length; i++) {
            compound.put("compound/" + natural[i], new StationRecipe(COMPOUND, elements(ChemData.NATURAL_RECIPES[i]),
                Chemistry.stack(ChemData.NATURAL_ITEMS[i], 1)));
        }
        Map<String, StationRecipe> lab = new TreeMap<>();
        for (LabReactions.Shown r : LabReactions.shown()) lab.put("lab_table/" + r.name, new StationRecipe(LAB, r.inputs, r.result));
        for (Map.Entry<String, StationRecipe> e : compound.entrySet()) {
            registry.register(e.getValue().setRegistryName(EduMod.id(e.getKey())));
            COMPOUND.recipes.add(e.getValue());
        }
        for (Map.Entry<String, StationRecipe> e : lab.entrySet()) {
            registry.register(e.getValue().setRegistryName(EduMod.id(e.getKey())));
            LAB.recipes.add(e.getValue());
        }
        registry.register(new BleachRecipe().setRegistryName(EduMod.id("bleach_leather")));
    }

    private EduRecipes() {
    }
}
