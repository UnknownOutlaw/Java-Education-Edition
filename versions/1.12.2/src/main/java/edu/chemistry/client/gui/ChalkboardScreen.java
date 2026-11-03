package edu.chemistry.client.gui;

import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.block.ChalkboardTile;
import edu.chemistry.network.ChalkboardNetwork;
import edu.chemistry.network.EduNetwork;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;

/**
 * The chalkboard editor: a dark panel titled with the board's name (Slate, Poster or Board) and a close cross, a text
 * box shaped like the chalkboard (it wraps exactly where the chalkboard does) and, for World Builders, a
 * "Locked: ON/OFF" button. Closing it saves.
 */
public class ChalkboardScreen extends GuiScreen {
    private static final int PANEL_BG = 0xFF313131;
    private static final int PANEL_EDGE = 0xFF1E1E1E;
    private static final int LABEL = 0xFFFFFF;
    private static final int LABEL_DIM = 0xC0C0C0;
    private static final int CHALK = 0xFFF0F0EC;
    private final BlockPos pos;
    private final ChalkboardBlock.Size size;
    private final boolean builder;
    private String text;
    private boolean locked;
    private boolean saved;
    private MultiLineTextBox box;
    private GuiButton lockButton;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public ChalkboardScreen(BlockPos pos) {
        this.pos = pos;
        Minecraft mc = Minecraft.getMinecraft();
        ChalkboardTile be = mc.world == null ? null : ChalkboardBlock.entity(mc.world, pos);
        this.size = be == null ? ChalkboardBlock.Size.SLATE : be.size();
        this.text = be == null ? "" : be.getText();
        this.locked = be != null && be.isLocked();
        this.builder = mc.player != null && ChalkboardBlock.isWorldBuilder(mc.player);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int boxW = this.size.textWidth + 8;
        int boxH = this.size.lines * this.fontRenderer.FONT_HEIGHT + 8;
        this.panelW = Math.max(boxW + 20, 120);
        this.panelH = 22 + boxH + 8 + (this.builder ? 30 : 2);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        int boxX = this.panelX + (this.panelW - boxW) / 2;
        int boxY = this.panelY + 22;
        this.box = new MultiLineTextBox(this.fontRenderer, boxX, boxY, boxW, boxH, CHALK, true, true);
        this.box.setMaxLength(ChalkboardTile.MAX_LENGTH);
        this.box.setText(this.text);
        // text that would wrap past the chalkboard's last line isn't taken
        this.box.setAccept(s -> this.box.lineCount(s) <= this.size.lines);
        this.box.setFocused(true);
        this.buttonList.clear();
        if (this.builder) {
            int bw = Math.min(150, this.panelW - 16);
            this.lockButton = new GuiButton(0, this.panelX + (this.panelW - bw) / 2, boxY + boxH + 6, bw, 20, this.lockLabel());
            this.buttonList.add(this.lockButton);
        }
    }

    private String lockLabel() {
        return I18n.format("chalkboardScreen.lock") + ": " + I18n.format(this.locked ? "options.on" : "options.off");
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == this.lockButton) {
            this.locked = !this.locked;
            button.displayString = this.lockLabel();
        }
    }

    private boolean overClose(int mx, int my) {
        int cx = this.panelX + this.panelW - 13;
        int cy = this.panelY + 4;
        return mx >= cx - 2 && mx < cx + 9 && my >= cy - 2 && my < cy + 10;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button == 0 && this.overClose(mx, my)) {
            this.mc.displayGuiScreen(null);
            return;
        }
        this.box.mouseClicked(mx, my, button);
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
            return;
        }
        this.box.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        this.box.tick();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        GuiUtil.fill(this.panelX - 1, this.panelY - 1, this.panelX + this.panelW + 1, this.panelY + this.panelH + 1, PANEL_EDGE);
        GuiUtil.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, PANEL_BG);
        this.box.draw();
        super.drawScreen(mouseX, mouseY, partial);
        this.drawCenteredString(this.fontRenderer, I18n.format("tile.edu." + this.size.name + ".name"), this.width / 2, this.panelY + 7, LABEL);
        int cx = this.panelX + this.panelW - 13;
        int cy = this.panelY + 4;
        this.fontRenderer.drawStringWithShadow("×", cx, cy, this.overClose(mouseX, mouseY) ? LABEL : LABEL_DIM);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.save();
    }

    private void save() {
        if (this.saved) return;
        this.saved = true;
        if (this.mc.getConnection() == null) return;
        EduNetwork.toServer(ChalkboardNetwork.EDIT, ChalkboardNetwork.edit(this.pos, this.box.getText(), this.locked));
    }
}
