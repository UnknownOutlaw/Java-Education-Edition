package edu.chemistry.client.gui;

import edu.chemistry.entity.NpcEntity;
import edu.chemistry.entity.NpcNetwork;
import edu.chemistry.network.EduNetwork;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

/**
 * The World Builder's NPC editor, like Bedrock's: the basic page has the skin picker, the name and the dialog; Advanced
 * Settings lists the NPC's commands and links (each with a button name; commands can also run when the dialog opens or
 * closes). Closing the editor saves.
 */
public class NpcEditScreen extends GuiScreen {
    private static final int W = 340;

    private static final class Action {
        boolean url;
        String name;
        String mode;
        String text;

        Action(NpcEntity.NpcAction a) {
            this.url = a.url;
            this.name = a.name;
            this.mode = a.mode;
            this.text = a.text;
        }

        NpcEntity.NpcAction freeze() {
            return new NpcEntity.NpcAction(this.url, this.name, this.url ? NpcEntity.NpcAction.BUTTON : this.mode, this.text);
        }
    }

    private final NpcEntity npc;
    private String name;
    private String skin;
    private String dialog;
    private final List<Action> actions = new ArrayList<>();
    private boolean advanced;
    private int pack;
    private int page;
    private boolean saved;
    private int panelX;
    private int panelY;
    private int panelH;
    private final List<Runnable> clicks = new ArrayList<>();
    private final List<GuiTextField> fields = new ArrayList<>();
    private final List<java.util.function.Consumer<String>> fieldSinks = new ArrayList<>();
    private final List<MultiLineTextBox> boxes = new ArrayList<>();
    private final List<java.util.function.Consumer<String>> boxSinks = new ArrayList<>();
    private final List<int[]> skinCells = new ArrayList<>();
    private final List<String> skinNames = new ArrayList<>();

    public NpcEditScreen(NpcEntity npc) {
        this.npc = npc;
        this.name = npc.getNpcName();
        this.skin = npc.getSkin();
        this.dialog = npc.getDialog();
        for (NpcEntity.NpcAction a : npc.getActions()) this.actions.add(new Action(a));
        for (int p = 0; p < NpcEntity.SKIN_PACKS.length; p++) {
            if (NpcEntity.skinsInPack(p).contains(this.skin)) this.pack = p;
        }
    }

    private int perPage() {
        return Math.max(1, Math.min(4, (this.height - 120) / 62));
    }

    private GuiButton button(int x, int y, int w, int h, String label, Runnable click) {
        GuiButton b = new GuiButton(this.clicks.size(), x, y, w, h, label);
        this.clicks.add(click);
        this.buttonList.add(b);
        return b;
    }

    private void field(GuiTextField f, java.util.function.Consumer<String> sink) {
        this.fields.add(f);
        this.fieldSinks.add(sink);
    }

    private void box(MultiLineTextBox b, java.util.function.Consumer<String> sink) {
        this.boxes.add(b);
        this.boxSinks.add(sink);
    }

    /** keeps what was typed, then lays the page out again */
    private void rebuild() {
        this.collect();
        this.initGui();
    }

    private void collect() {
        for (int i = 0; i < this.fields.size(); i++) this.fieldSinks.get(i).accept(this.fields.get(i).getText());
        for (int i = 0; i < this.boxes.size(); i++) this.boxSinks.get(i).accept(this.boxes.get(i).getText());
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.clicks.clear();
        this.fields.clear();
        this.fieldSinks.clear();
        this.boxes.clear();
        this.boxSinks.clear();
        this.skinCells.clear();
        this.skinNames.clear();
        this.panelH = this.advanced ? 70 + this.perPage() * 62 : 200;
        this.panelX = (this.width - W) / 2;
        this.panelY = Math.max(4, (this.height - this.panelH) / 2);
        if (this.advanced) this.initAdvanced();
        else this.initBasic();
        this.button(this.panelX + W - 18, this.panelY + 4, 14, 14, "×", () -> this.mc.displayGuiScreen(null));
    }

    private void initBasic() {
        int x = this.panelX;
        int y = this.panelY;
        // skin picker: pack arrows and a 5 x 2 grid of faces
        this.button(x + 8, y + 22, 16, 16, "<", () -> {
            this.pack = (this.pack + NpcEntity.SKIN_PACKS.length - 1) % NpcEntity.SKIN_PACKS.length;
            this.rebuild();
        });
        this.button(x + 8 + 140 - 16, y + 22, 16, 16, ">", () -> {
            this.pack = (this.pack + 1) % NpcEntity.SKIN_PACKS.length;
            this.rebuild();
        });
        List<String> skins = NpcEntity.skinsInPack(this.pack);
        for (int i = 0; i < skins.size(); i++) {
            this.skinCells.add(new int[] {x + 8 + (i % 5) * 28, y + 44 + (i / 5) * 34});
            this.skinNames.add(skins.get(i));
        }
        int rx = x + 160;
        GuiTextField nameBox = new GuiTextField(0, this.fontRenderer, rx, y + 32, W - 160 - 10, 18);
        nameBox.setMaxStringLength(64);
        nameBox.setText(this.name);
        this.field(nameBox, s -> this.name = s);
        MultiLineTextBox dialogBox = new MultiLineTextBox(this.fontRenderer, rx, y + 66, W - 160 - 10, 92, 0xFFE0E0E0, true, true);
        dialogBox.setMaxLength(1000);
        dialogBox.setPlaceholder(I18n.format("npcscreen.addtext"));
        dialogBox.setText(this.dialog);
        this.box(dialogBox, s -> this.dialog = s);
        this.button(x + 8, y + this.panelH - 28, 150, 20, I18n.format("npcscreen.advancedsettings"), () -> {
            this.advanced = true;
            this.rebuild();
        });
        this.button(x + W - 108, y + this.panelH - 28, 100, 20, I18n.format("gui.done"), () -> this.mc.displayGuiScreen(null));
    }

    private static String modeKey(String mode) {
        if (NpcEntity.NpcAction.ON_ENTER.equals(mode)) return "npcscreen.action.onEnter";
        if (NpcEntity.NpcAction.ON_EXIT.equals(mode)) return "npcscreen.action.onExit";
        return "npcscreen.action.buttonmode";
    }

    private void initAdvanced() {
        int x = this.panelX;
        int y = this.panelY;
        int per = this.perPage();
        int pages = Math.max(1, (this.actions.size() + per - 1) / per);
        this.page = Math.min(this.page, pages - 1);
        for (int k = 0; k < per; k++) {
            int index = this.page * per + k;
            if (index >= this.actions.size()) break;
            Action a = this.actions.get(index);
            int ry = y + 24 + k * 62;
            GuiTextField nameBox = new GuiTextField(1 + k, this.fontRenderer, x + 70, ry, 150, 18);
            nameBox.setMaxStringLength(64);
            nameBox.setText(a.name);
            this.field(nameBox, s -> a.name = s);
            if (!a.url) {
                GuiButton[] mode = new GuiButton[1];
                mode[0] = this.button(x + 224, ry - 1, 84, 20, I18n.format(modeKey(a.mode)), () -> {
                    a.mode = NpcEntity.NpcAction.BUTTON.equals(a.mode) ? NpcEntity.NpcAction.ON_ENTER
                        : NpcEntity.NpcAction.ON_ENTER.equals(a.mode) ? NpcEntity.NpcAction.ON_EXIT : NpcEntity.NpcAction.BUTTON;
                    mode[0].displayString = I18n.format(modeKey(a.mode));
                });
            }
            this.button(x + W - 28, ry - 1, 20, 20, "✖", () -> {
                this.collect();
                this.actions.remove(a);
                this.initGui();
            });
            MultiLineTextBox text = new MultiLineTextBox(this.fontRenderer, x + 70, ry + 21, W - 70 - 8, 34, 0xFFE0E0E0, true, true);
            text.setMaxLength(a.url ? 512 : 2000);
            text.setPlaceholder(I18n.format(a.url ? "npcscreen.action.url.placeholder" : "npcscreen.action.command.placeholder"));
            text.setText(a.text);
            this.box(text, s -> a.text = s);
        }
        int by = y + this.panelH - 28;
        if (pages > 1) {
            this.button(x + 8, by - 24, 20, 20, "<", () -> {
                this.page = Math.max(0, this.page - 1);
                this.rebuild();
            }).enabled = this.page > 0;
            this.button(x + W - 28, by - 24, 20, 20, ">", () -> {
                this.page++;
                this.rebuild();
            }).enabled = this.page < pages - 1;
        }
        this.button(x + 8, by, 100, 20, I18n.format("npcscreen.addcommand"), () -> {
            this.collect();
            this.actions.add(new Action(new NpcEntity.NpcAction(false, "", NpcEntity.NpcAction.BUTTON, "")));
            this.page = (this.actions.size() - 1) / per;
            this.initGui();
        });
        this.button(x + 112, by, 100, 20, I18n.format("npcscreen.addurl"), () -> {
            this.collect();
            this.actions.add(new Action(new NpcEntity.NpcAction(true, "", NpcEntity.NpcAction.BUTTON, "")));
            this.page = (this.actions.size() - 1) / per;
            this.initGui();
        });
        this.button(x + W - 108, by, 100, 20, I18n.format("gui.back"), () -> {
            this.advanced = false;
            this.rebuild();
        });
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id >= 0 && button.id < this.clicks.size()) this.clicks.get(button.id).run();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (GuiTextField f : this.fields) f.mouseClicked(mx, my, button);
        for (MultiLineTextBox b : this.boxes) b.mouseClicked(mx, my, button);
        for (int i = 0; i < this.skinCells.size(); i++) {
            int[] c = this.skinCells.get(i);
            if (button == 0 && GuiUtil.in(mx, my, c[0], c[1], 26, 32)) {
                this.skin = this.skinNames.get(i);
                this.mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(
                    net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return;
            }
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key != Keyboard.KEY_ESCAPE) {
            for (GuiTextField f : this.fields) {
                if (f.isFocused()) {
                    f.textboxKeyTyped(c, key);
                    return;
                }
            }
            for (MultiLineTextBox b : this.boxes) {
                if (b.isFocused()) {
                    b.keyTyped(c, key);
                    return;
                }
            }
        }
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        for (GuiTextField f : this.fields) f.updateCursorCounter();
        for (MultiLineTextBox b : this.boxes) b.tick();
    }

    private void centred(String s, int x, int y, int color) {
        this.fontRenderer.drawStringWithShadow(s, x - this.fontRenderer.getStringWidth(s) / 2, y, color);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        int x = this.panelX;
        int y = this.panelY;
        GuiUtil.fill(x - 1, y - 1, x + W + 1, y + this.panelH + 1, NpcDialogScreen.PANEL_EDGE);
        GuiUtil.fill(x, y, x + W, y + this.panelH, NpcDialogScreen.PANEL_BG);
        if (!this.advanced) {
            GuiUtil.fill(x + 6, y + 42, x + 150, y + 112, 0xFF8BB0D0);
            for (int i = 0; i < this.skinCells.size(); i++) {
                int[] c = this.skinCells.get(i);
                String s = this.skinNames.get(i);
                boolean selected = s.equals(this.skin);
                boolean hover = GuiUtil.in(mouseX, mouseY, c[0], c[1], 26, 32);
                GuiUtil.fill(c[0], c[1], c[0] + 26, c[1] + 32, selected ? 0xFFFFFFFF : hover ? 0xFFAAAAAA : 0xFF555555);
                GuiUtil.fill(c[0] + 1, c[1] + 1, c[0] + 25, c[1] + 31, 0xFF6F8FAA);
                NpcDialogScreen.drawFace(s, c[0] + 5, c[1] + 1, 2);
            }
        }
        for (GuiTextField f : this.fields) f.drawTextBox();
        for (MultiLineTextBox b : this.boxes) b.draw();
        super.drawScreen(mouseX, mouseY, partial);
        this.centred(I18n.format(this.advanced ? "npcscreen.advancedtitle" : "npcscreen.basictitle"), x + W / 2, y + 7, 0xFFFFFF);
        if (!this.advanced) {
            this.centred(I18n.format("npcscreen.pack." + NpcEntity.SKIN_PACKS[this.pack][0]), x + 8 + 70, y + 26, 0xFFFFFF);
            this.fontRenderer.drawString(I18n.format("npcscreen.appearance"), x + 8, y + 120, 0xAAAAAA);
            NpcDialogScreen.drawFace(this.skin, x + 10, y + 134, 4);
            this.fontRenderer.drawString(this.skin.replace("npc_", ""), x + 48, y + 148, 0xDDDDDD);
            this.fontRenderer.drawString(I18n.format("npcscreen.name"), x + 160, y + 22, 0xFFFFFF);
            this.fontRenderer.drawString(I18n.format("npcscreen.dialog"), x + 160, y + 56, 0xFFFFFF);
        } else {
            int per = this.perPage();
            for (int k = 0; k < per; k++) {
                int index = this.page * per + k;
                if (index >= this.actions.size()) break;
                Action act = this.actions.get(index);
                int ry = y + 24 + k * 62;
                this.fontRenderer.drawString(I18n.format(act.url ? "npcscreen.action.url.title" : "npcscreen.action.command.title"), x + 8, ry + 5, 0xFFFFFF);
                GuiTextField f = this.fields.get(k);
                if (f.getText().isEmpty() && !f.isFocused()) {
                    this.fontRenderer.drawString(I18n.format("npcscreen.action.buttonname"), x + 74, ry + 5, 0x808080);
                }
            }
            if (this.actions.isEmpty()) {
                int by = y + this.panelH - 28;
                this.helpAbove(x + 8, by, "npcscreen.help.command.a", "npcscreen.help.command.b");
                this.helpAbove(x + 112, by, "npcscreen.help.url.a", "npcscreen.help.url.b");
            }
        }
    }

    /** help text wrapped to a 100-wide button and drawn so its last line sits just above the button */
    private void helpAbove(int x, int buttonY, String first, String second) {
        List<String> lines = new ArrayList<>();
        lines.addAll(this.fontRenderer.listFormattedStringToWidth(I18n.format(first), 100));
        lines.addAll(this.fontRenderer.listFormattedStringToWidth(I18n.format(second), 100));
        int top = buttonY - 4 - lines.size() * this.fontRenderer.FONT_HEIGHT;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            this.fontRenderer.drawString(line, x + (100 - this.fontRenderer.getStringWidth(line)) / 2, top + i * this.fontRenderer.FONT_HEIGHT, 0xAAAAAA);
        }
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
        this.collect();
        List<NpcEntity.NpcAction> out = new ArrayList<>();
        for (Action a : this.actions) out.add(a.freeze());
        if (Minecraft.getMinecraft().getConnection() != null) {
            EduNetwork.toServer(NpcNetwork.EDIT, NpcNetwork.editMessage(this.npc, this.name, this.skin, this.dialog, out));
        }
    }
}
