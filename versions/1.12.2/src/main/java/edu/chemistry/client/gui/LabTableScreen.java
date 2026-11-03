package edu.chemistry.client.gui;

import edu.chemistry.EduMod;
import edu.chemistry.menu.LabTableMenu;
import edu.chemistry.registry.EduRecipes;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;

public class LabTableScreen extends EduContainerScreen<LabTableMenu> {
    private static final String[] TOOLS = {"beaker", "flask", "jar"};
    private static final int[] FRAMES = {17, 21, 29};
    private static final int TOOLS_X = 13;
    private static final int TOOLS_Y = 14;
    private GuiButton combine;
    /** ticks since Combine was pressed, -1 = idle */
    private int animTicks = -1;
    private final StationRecipeBook book = new StationRecipeBook(EduRecipes.LAB);

    public LabTableScreen(LabTableMenu menu) {
        super(menu, "tile.edu.lab_table.name", EduMod.id("textures/gui/container/lab_table.png"), 176, 200);
    }

    @Override
    protected StationRecipeBook recipeBook() {
        return this.book;
    }

    /** left of the Combine button */
    @Override
    protected int[] recipeButtonPos() {
        return new int[] {12, 87};
    }

    @Override
    protected List<Slot> gridSlots() {
        return this.menu.inventorySlots.subList(0, 9);
    }

    @Override
    public void initGui() {
        super.initGui();
        this.combine = new GuiButton(1, this.guiLeft + 38, this.guiTop + 89, 100, 14, I18n.format("gui.edu.combine"));
        this.buttonList.add(this.combine);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button == this.combine) {
            this.sendButton(LabTableMenu.BUTTON_COMBINE);
            this.animTicks = 0;
            return;
        }
        super.actionPerformed(button);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.combine != null) this.combine.enabled = this.menu.hasIngredients();
        if (this.animTicks >= 0 && ++this.animTicks > 60) this.animTicks = -1;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partial, mouseX, mouseY);
        for (int i = 0; i < 3; i++) {
            int x = this.guiLeft + TOOLS_X + i * 50 + (i == 2 ? 5 : 0);
            int y = this.guiTop + TOOLS_Y;
            if (this.animTicks >= 0) {
                // 10 fps flip book, like Bedrock
                int frame = Math.min(FRAMES[i] - 1, (int) ((this.animTicks + partial) / 2.0F));
                ResourceLocation tex = EduMod.id("textures/gui/lab/" + TOOLS[i] + "_active.png");
                GuiUtil.blit(tex, x, y, frame * 45.0F, 0.0F, 45, 45, FRAMES[i] * 45, 45);
            } else {
                GuiUtil.blit(EduMod.id("textures/gui/lab/" + TOOLS[i] + "_default.png"), x, y, 0.0F, 0.0F, 45, 45, 45, 45);
            }
        }
    }
}
