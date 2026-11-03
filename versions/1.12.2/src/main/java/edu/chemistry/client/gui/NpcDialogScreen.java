package edu.chemistry.client.gui;

import edu.chemistry.EduPermissions;
import edu.chemistry.client.code.CodeBuilderClient;
import edu.chemistry.client.render.NpcRenderer;
import edu.chemistry.entity.NpcEntity;
import edu.chemistry.entity.NpcNetwork;
import edu.chemistry.network.EduNetwork;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

/**
 * What a student sees when talking to an NPC: the NPC's face, its name and dialog in a speech bubble, and its buttons
 * underneath. Opening and closing it triggers the NPC's On Enter / On Exit commands.
 */
public class NpcDialogScreen extends GuiScreen implements GuiYesNoCallback {
    static final int PANEL_BG = 0xF0313131;
    static final int PANEL_EDGE = 0xFF1E1E1E;
    static final int BUBBLE = 0xFFE6E6E6;
    static final int BUBBLE_TEXT = 0x303030;
    private static final int W = 320;
    private static final int CLOSE = 1000;
    private static final int EDIT = 1001;
    private final NpcEntity npc;
    private final List<NpcEntity.NpcAction> actions;
    private final List<NpcEntity.NpcAction> buttons = new ArrayList<>();
    private List<String> lines = Collections.emptyList();
    private int scroll;
    private int panelX;
    private int panelY;
    private int panelH;
    private int textX;
    private int textY;
    private int textW;
    private int textH;
    private boolean closed;
    private String pendingUrl;

    public NpcDialogScreen(NpcEntity npc) {
        this.npc = npc;
        this.actions = npc.getActions();
        EduNetwork.toServer(NpcNetwork.OPEN, NpcNetwork.message(npc));
    }

    /** the skin's face (and hat layer), drawn at {@code scale} screen pixels per skin pixel */
    static void drawFace(String skin, int x, int y, int scale) {
        ResourceLocation tex = NpcRenderer.skinTexture(skin);
        GuiUtil.bind(tex);
        net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        Gui.drawScaledCustomSizeModalRect(x, y, 8, 8, 8, 10, 8 * scale, 10 * scale, 64, 64);
        Gui.drawScaledCustomSizeModalRect(x, y, 40, 8, 8, 8, 8 * scale, 8 * scale, 64, 64);
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        this.buttons.clear();
        for (NpcEntity.NpcAction a : this.actions) if (a.url || a.mode.equals(NpcEntity.NpcAction.BUTTON)) this.buttons.add(a);
        int rows = (this.buttons.size() + 1) / 2;
        this.textW = W - 88 - 16;
        this.textH = 70;
        this.panelH = 24 + this.textH + 12 + rows * 24 + 8;
        this.panelX = (this.width - W) / 2;
        this.panelY = Math.max(4, this.height - this.panelH - 30);
        this.textX = this.panelX + 88 + 6;
        this.textY = this.panelY + 24 + 4;
        this.lines = TextWrap.strings(this.fontRenderer, this.npc.getDialog(), this.textW - 8);
        int bw = (W - 24 - 6) / 2;
        for (int i = 0; i < this.buttons.size(); i++) {
            NpcEntity.NpcAction a = this.buttons.get(i);
            int bx = this.panelX + 12 + (i % 2) * (bw + 6);
            int by = this.panelY + 24 + this.textH + 12 + (i / 2) * 24;
            String label = a.name.trim().isEmpty() ? (a.url ? "Link" : "Button " + (i + 1)) : a.name;
            this.buttonList.add(new GuiButton(i, bx, by, bw, 20, label));
        }
        this.buttonList.add(new GuiButton(CLOSE, this.panelX + W - 18, this.panelY + 4, 14, 14, "×"));
        // World Builders can switch to the editor from the dialog
        if (this.mc.player != null && EduPermissions.isWorldBuilder(this.mc.player)) {
            this.buttonList.add(new GuiButton(EDIT, this.panelX + W - 18 - 4 - 70, this.panelY + 3, 70, 16, I18n.format("npcscreen.editdialog")));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == CLOSE) {
            this.mc.displayGuiScreen(null);
        } else if (button.id == EDIT) {
            this.mc.displayGuiScreen(new NpcEditScreen(this.npc));
        } else if (button.id >= 0 && button.id < this.buttons.size()) {
            NpcEntity.NpcAction a = this.buttons.get(button.id);
            if (a.url) {
                String url = a.text.trim();
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    this.pendingUrl = url;
                    this.mc.displayGuiScreen(new GuiConfirmOpenLink(this, url, 0, false));
                }
            } else {
                NBTTagCompound t = NpcNetwork.message(this.npc);
                t.setInteger("index", this.actions.indexOf(a));
                EduNetwork.toServer(NpcNetwork.BUTTON, t);
            }
        }
    }

    /** the link question answered */
    @Override
    public void confirmClicked(boolean yes, int id) {
        if (yes && this.pendingUrl != null) CodeBuilderClient.openInBrowser(this.pendingUrl);
        this.pendingUrl = null;
        this.mc.displayGuiScreen(this);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        int x = this.panelX;
        int y = this.panelY;
        GuiUtil.fill(x - 1, y - 1, x + W + 1, y + this.panelH + 1, PANEL_EDGE);
        GuiUtil.fill(x, y, x + W, y + this.panelH, PANEL_BG);
        // portrait
        GuiUtil.fill(x + 8, y + 24, x + 8 + 72, y + 24 + this.textH, 0xFF8BB0D0);
        drawFace(this.npc.getSkin(), x + 8 + 12, y + 24 + 5, 6);
        // speech bubble with a little point toward the NPC
        GuiUtil.fill(this.textX, this.textY - 4, this.textX + this.textW, this.textY - 4 + this.textH, BUBBLE);
        GuiUtil.fill(this.textX - 4, this.textY + 10, this.textX, this.textY + 18, BUBBLE);
        super.drawScreen(mouseX, mouseY, partial);
        this.fontRenderer.drawStringWithShadow(this.npc.getNpcName(), x + 8, y + 8, 0xFFFFFF);
        int visible = (this.textH - 8) / this.fontRenderer.FONT_HEIGHT;
        for (int i = 0; i < visible && i + this.scroll < this.lines.size(); i++) {
            this.fontRenderer.drawString(this.lines.get(i + this.scroll), this.textX + 4, this.textY + i * this.fontRenderer.FONT_HEIGHT, BUBBLE_TEXT);
        }
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        int dy = Mouse.getEventDWheel();
        if (dy != 0) {
            int visible = (this.textH - 8) / this.fontRenderer.FONT_HEIGHT;
            int max = Math.max(0, this.lines.size() - visible);
            this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.signum(dy)));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        // a link question or the editor isn't leaving the NPC
        if (this.pendingUrl != null || this.closed) return;
        GuiScreen next = Minecraft.getMinecraft().currentScreen;
        if (next instanceof GuiConfirmOpenLink) return;
        this.closed = true;
        EduNetwork.toServer(NpcNetwork.CLOSE, NpcNetwork.message(this.npc));
    }
}
