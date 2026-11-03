package edu.chemistry.client.gui;

import edu.chemistry.EduMod;
import edu.chemistry.menu.MaterialReducerMenu;
import net.minecraft.client.resources.I18n;

public class MaterialReducerScreen extends EduContainerScreen<MaterialReducerMenu> {
    public MaterialReducerScreen(MaterialReducerMenu menu) {
        super(menu, "tile.edu.material_reducer.name", EduMod.id("textures/gui/container/material_reducer.png"), 205, 200);
        this.inventoryLabelX = MaterialReducerMenu.INV_X;
        this.inventoryLabelY = MaterialReducerMenu.INV_Y - 11;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partial, mouseX, mouseY);
        if (this.menu.isLocked() || this.menu.isUnknown()) {
            int x = this.guiLeft + MaterialReducerMenu.INPUT_X - 1;
            int y = this.guiTop + MaterialReducerMenu.INPUT_Y - 1;
            GuiUtil.fill(x, y, x + 18, y + 18, 0x80FF2020);
        }
    }

    @Override
    protected void drawLabels(int mouseX, int mouseY) {
        super.drawLabels(mouseX, mouseY);
        if (this.menu.isUnknown()) this.fontRenderer.drawString(I18n.format("gui.edu.cannot_reduce"), 120, 15, 0xA02020);
    }
}
