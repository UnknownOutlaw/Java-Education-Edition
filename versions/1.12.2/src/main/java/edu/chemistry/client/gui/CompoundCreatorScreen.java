package edu.chemistry.client.gui;

import edu.chemistry.EduMod;
import edu.chemistry.data.ChemData;
import edu.chemistry.item.CompoundItem;
import edu.chemistry.menu.CompoundCreatorMenu;
import edu.chemistry.registry.EduRecipes;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class CompoundCreatorScreen extends EduContainerScreen<CompoundCreatorMenu> {
    private final StationRecipeBook book = new StationRecipeBook(EduRecipes.COMPOUND);

    public CompoundCreatorScreen(CompoundCreatorMenu menu) {
        super(menu, "tile.edu.compound_creator.name", EduMod.id("textures/gui/container/compound_creator.png"), 184, 167);
        this.inventoryLabelX = 12;
        // title 1px higher than the vanilla default (6)
        this.titleY = 5;
    }

    @Override
    protected StationRecipeBook recipeBook() {
        return this.book;
    }

    /** left of the element grid */
    @Override
    protected int[] recipeButtonPos() {
        return new int[] {7, 20};
    }

    @Override
    protected List<Slot> gridSlots() {
        return this.menu.inventorySlots.subList(1, 10);
    }

    @Override
    protected Slot resultSlot() {
        return this.menu.getSlot(0);
    }

    static String formula(ItemStack stack) {
        if (stack.getItem() instanceof CompoundItem) {
            String id = ((CompoundItem) stack.getItem()).compoundId();
            for (int i = 0; i < ChemData.COMPOUND_IDS.length; i++) {
                if (ChemData.COMPOUND_IDS[i].equals(id)) return ChemData.COMPOUND_FORMULAS[i];
            }
        }
        if (stack.getItem() == Items.COAL && stack.getMetadata() == 1) return "C₇H₄O";
        if (stack.getItem() == Items.DYE && stack.getMetadata() == 0) return "FeSO₄";
        if (stack.getItem() == Items.SUGAR) return "C₆H₁₂O₆";
        return "";
    }

    @Override
    protected void drawLabels(int mouseX, int mouseY) {
        super.drawLabels(mouseX, mouseY);
        ItemStack result = this.menu.getSlot(0).getStack();
        if (!result.isEmpty()) {
            String f = formula(result);
            if (!f.isEmpty()) {
                int w = this.fontRenderer.getStringWidth(f);
                this.fontRenderer.drawString(f, Math.min(this.xSize - 4 - w, 146 - w / 2), 66, TITLE_COLOR);
            }
        }
    }
}
