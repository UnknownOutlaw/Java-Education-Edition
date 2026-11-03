package edu.chemistry.client.gui;

import edu.chemistry.EduMod;
import edu.chemistry.menu.ElementConstructorMenu;
import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.math.MathHelper;

/**
 * Bedrock layout: three columns (p, e, n) each with a number box, +, a vertical slider and -, then a Bohr model of the
 * atom, the microscope and the output slot.
 */
public class ElementConstructorScreen extends EduContainerScreen<ElementConstructorMenu> {
    /** column order on screen: protons, electrons, neutrons (like Bedrock) */
    private static final int[] ORDER = {ElementConstructorMenu.PROTONS, ElementConstructorMenu.ELECTRONS, ElementConstructorMenu.NEUTRONS};
    private static final String[] LABELS = {"p", "e", "n"};
    /** Bedrock's $proton_color, $electron_color, $neutron_color */
    private static final int[] COLORS = {0xFF527CE2, 0xFFE26652, 0xFFE4B257};
    private static final int[] ICON_U = {0, 10, 20};
    private static final int COL_X = 4;
    private static final int COL_W = 26;
    private static final int SLIDER_Y = 70;
    private static final int SLIDER_H = 128;

    private final GuiTextField[] boxes = new GuiTextField[3];
    /** the slider being dragged, or -1 */
    private int dragging = -1;

    public ElementConstructorScreen(ElementConstructorMenu menu) {
        super(menu, "tile.edu.element_constructor.name", EduMod.id("textures/gui/container/element_constructor.png"), 250, 220);
    }

    private static int colX(int col) {
        return COL_X + col * COL_W;
    }

    @Override
    public void initGui() {
        super.initGui();
        for (int col = 0; col < 3; col++) {
            int x = colX(col);
            GuiTextField box = new GuiTextField(col, this.fontRenderer, this.guiLeft + x + 1, this.guiTop + 31 + 6, 22, 9);
            box.setMaxStringLength(3);
            // no built-in border: it left too little room, so three-digit numbers didn't fit
            box.setEnableBackgroundDrawing(false);
            box.setText(String.valueOf(this.menu.value(ORDER[col])));
            this.boxes[col] = box;
            this.buttonList.add(new GuiButton(10 + col, this.guiLeft + x + 6, this.guiTop + 53, 12, 12, "+"));
            this.buttonList.add(new GuiButton(20 + col, this.guiLeft + x + 6, this.guiTop + 203, 12, 12, "-"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id >= 10 && button.id < 13) {
            int which = ORDER[button.id - 10];
            this.change(which, this.menu.value(which) + 1);
        } else if (button.id >= 20 && button.id < 23) {
            int which = ORDER[button.id - 20];
            this.change(which, this.menu.value(which) - 1);
        } else {
            super.actionPerformed(button);
        }
    }

    private void change(int which, int value) {
        value = MathHelper.clamp(value, 0, ElementConstructorMenu.max(which));
        if (value == this.menu.value(which)) return;
        int id = ElementConstructorMenu.buttonId(which, value);
        this.menu.clickButton(this.mc.player, id);
        this.sendButton(id);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        for (int col = 0; col < 3; col++) {
            GuiTextField box = this.boxes[col];
            if (box == null) continue;
            box.updateCursorCounter();
            int v = this.menu.value(ORDER[col]);
            if (!box.isFocused() && !box.getText().equals(String.valueOf(v))) box.setText(String.valueOf(v));
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        for (int col = 0; col < 3; col++) {
            GuiTextField box = this.boxes[col];
            if (box != null && box.isFocused() && key != 1) {
                if (Character.isDigit(c) || key == 14 || key == 211 || key == 203 || key == 205 || key == 199 || key == 207) {
                    box.textboxKeyTyped(c, key);
                    String digits = box.getText().replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) this.change(ORDER[col], Integer.parseInt(digits));
                }
                if (key == 28 || key == 156) box.setFocused(false);
                return;
            }
        }
        super.keyTyped(c, key);
    }

    private int sliderAt(int mx, int my) {
        for (int col = 0; col < 3; col++) {
            int x = this.guiLeft + colX(col) + 6;
            int y = this.guiTop + SLIDER_Y;
            if (GuiUtil.in(mx, my, x - 2, y - 4, 16, SLIDER_H + 8)) return col;
        }
        return -1;
    }

    private void setFromMouse(int col, int my) {
        int which = ORDER[col];
        double f = 1.0 - (my - (this.guiTop + SLIDER_Y + 1)) / (double) (SLIDER_H - 2);
        this.change(which, (int) Math.round(MathHelper.clamp(f, 0.0, 1.0) * ElementConstructorMenu.max(which)));
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (GuiTextField box : this.boxes) if (box != null) box.mouseClicked(mx, my, button);
        int col = this.sliderAt(mx, my);
        if (col >= 0 && button == 0) {
            this.dragging = col;
            this.setFromMouse(col, my);
            return;
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (this.dragging >= 0) {
            this.setFromMouse(this.dragging, my);
            return;
        }
        super.mouseClickMove(mx, my, button, time);
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        this.dragging = -1;
        super.mouseReleased(mx, my, state);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partial, mouseX, mouseY);
        if (!this.menu.getSlot(0).getHasStack()) {
            this.blit(this.guiLeft + ElementConstructorMenu.OUTPUT_X, this.guiTop + ElementConstructorMenu.OUTPUT_Y, 62, 224, 16, 16);
        }
        for (int col = 0; col < 3; col++) {
            int x = this.guiLeft + colX(col);
            int y = this.guiTop + 31;
            boolean focused = this.boxes[col] != null && this.boxes[col].isFocused();
            GuiUtil.fill(x, y, x + 24, y + 20, focused ? 0xFFFFFFFF : 0xFFA0A0A0);
            GuiUtil.fill(x + 1, y + 1, x + 23, y + 19, 0xFF000000);
            if (this.boxes[col] != null) this.boxes[col].drawTextBox();
            this.drawSlider(col, mouseX, mouseY);
        }
        this.drawBohrModel(partial, this.guiLeft + 138, this.guiTop + 73);
    }

    /** Bedrock-style vertical slider: bottom = 0, coloured fill */
    private void drawSlider(int col, int mouseX, int mouseY) {
        int which = ORDER[col];
        int x = this.guiLeft + colX(col) + 6;
        int y = this.guiTop + SLIDER_Y;
        int w = 12;
        int h = SLIDER_H;
        boolean hover = this.sliderAt(mouseX, mouseY) == col || this.dragging == col;
        GuiUtil.fill(x, y, x + w, y + h, 0xFF1E1E1E);
        GuiUtil.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? 0xFF5A5A5A : 0xFF4A4A4A);
        double fraction = this.menu.value(which) / (double) ElementConstructorMenu.max(which);
        int fillH = (int) Math.round((h - 2) * fraction);
        GuiUtil.fill(x + 1, y + h - 1 - fillH, x + w - 1, y + h - 1, COLORS[col]);
        // handle 16x10
        int hy = MathHelper.clamp(y + h - 1 - fillH - 5, y - 4, y + h - 6);
        GuiUtil.fill(x - 2, hy, x + w + 2, hy + 10, 0xFF1E1E1E);
        GuiUtil.fill(x - 1, hy + 1, x + w + 1, hy + 9, hover ? 0xFFFFFFFF : 0xFFD0D0D0);
        GuiUtil.fill(x - 1, hy + 8, x + w + 1, hy + 9, 0xFF8B8B8B);
    }

    /** Nucleus of protons and neutrons, electrons on shells around it (2, 8, 18, 32, 32, 18, 8). */
    private void drawBohrModel(float partial, int cx, int cy) {
        int p = this.menu.value(ElementConstructorMenu.PROTONS);
        int n = this.menu.value(ElementConstructorMenu.NEUTRONS);
        int e = this.menu.value(ElementConstructorMenu.ELECTRONS);
        int[] capacity = {2, 8, 18, 32, 32, 18, 8};
        int shells = 0;
        for (int left = e, i = 0; left > 0 && i < capacity.length; i++) {
            shells++;
            left -= capacity[i];
        }
        float time = (this.mc.player.ticksExisted + partial) * 0.02F;
        for (int s = 0; s < shells; s++) {
            int r = 20 + s * 5;
            for (int k = 0; k < 64; k++) {
                double ang = k * Math.PI * 2 / 64;
                int x = cx + (int) Math.round(Math.cos(ang) * r);
                int y = cy + (int) Math.round(Math.sin(ang) * r);
                GuiUtil.fill(x, y, x + 1, y + 1, 0x80303030);
            }
        }
        // nucleus: protons and neutrons packed in a little spiral, capped so it stays inside the first shell
        int shown = Math.min(p + n, 24);
        int shownP = p + n == 0 ? 0 : Math.round(shown * (p / (float) (p + n)));
        for (int i = shown - 1; i >= 0; i--) {
            double r = Math.sqrt(i) * 3.0;
            double ang = i * 2.39996;
            int x = cx + (int) Math.round(Math.cos(ang) * r) - 4;
            int y = cy + (int) Math.round(Math.sin(ang) * r) - 4;
            boolean proton = (i + 1) * shownP / shown > i * shownP / shown;
            this.blit(x, y, proton ? ICON_U[0] : ICON_U[2], 224, 9, 9);
        }
        int left = e;
        for (int s = 0; s < shells; s++) {
            int count = Math.min(left, capacity[s]);
            left -= count;
            int r = 20 + s * 5;
            double spin = time * (s % 2 == 0 ? 1 : -1) / (1 + s * 0.3);
            for (int k = 0; k < count; k++) {
                double ang = spin + k * Math.PI * 2 / count;
                int x = cx + (int) Math.round(Math.cos(ang) * r) - 2;
                int y = cy + (int) Math.round(Math.sin(ang) * r) - 2;
                GuiUtil.fill(x, y, x + 4, y + 4, COLORS[1]);
                GuiUtil.fill(x + 1, y, x + 3, y + 1, 0xFFF29A8C);
            }
        }
    }

    @Override
    protected void drawLabels(int mouseX, int mouseY) {
        this.drawTitle();
        for (int col = 0; col < 3; col++) {
            int x = colX(col);
            this.fontRenderer.drawString(LABELS[col], x + 6, 19, TITLE_COLOR);
            this.blit(x + 13, 18, ICON_U[col], 224, 9, 9);
        }
    }
}
