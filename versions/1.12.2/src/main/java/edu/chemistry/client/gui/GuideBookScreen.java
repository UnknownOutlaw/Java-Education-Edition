package edu.chemistry.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.chemistry.EduMod;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * The Education Edition guide book: an open book with two pages side by side, coloured bookmarks down the side for its chapters,
 * and every recipe drawn with the real items (hover one to see its name). Its pages come from
 * assets/edu/guide/pages.json, generated from the mod's own recipes.
 */
public class GuideBookScreen extends GuiScreen {
    private static final ResourceLocation BOOK = EduMod.id("textures/gui/guide/book.png");
    private static final ResourceLocation SLOT_TEXTURE = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation ARROW_TEXTURE = new ResourceLocation("textures/gui/container/crafting_table.png");
    private static final int BOOK_W = 296;
    private static final int BOOK_H = 184;
    private static final int PAGE_W = 116;
    private static final int LEFT_PAGE_X = 20;
    private static final int RIGHT_PAGE_X = 160;
    private static final int CONTENT_TOP = 12;
    private static final int TEXT_BOTTOM = 147;
    private static final int TEXT = 0x2B2118;
    private static final int SOFT = 0x7A6650;
    private static final int TEAL = 0xFF1F6B64;
    private static final int TAB_H = 20;
    private static final int TAB_STEP = 22;
    private static final int CONTENTS_TOP = 34;
    private static final int CONTENTS_STEP = 18;
    /** where you were, so the book opens on the same pages next time */
    private static int lastSpread;

    private static final class Slot {
        final int x;
        final int y;
        final ItemStack stack;

        Slot(int x, int y, ItemStack stack) {
            this.x = x;
            this.y = y;
            this.stack = stack;
        }
    }

    private static final class Chapter {
        final String label;
        final int page;
        final ItemStack icon;
        final int color;

        Chapter(String label, int page, ItemStack icon, int color) {
            this.label = label;
            this.page = page;
            this.icon = icon;
            this.color = color;
        }
    }

    private static final class Page {
        String kind;
        String title;
        String subtitle;
        ItemStack station;
        List<ItemStack> inputs;
        List<ItemStack> outputs;
        boolean grid;
        String text;
        boolean chapter;
        ItemStack icon;
        List<ItemStack> show;
        int section;
    }

    /** one page as shown: a page of the guide, the rest of its notes when they didn't all fit, or a blank page */
    private static final class View {
        final Page page;
        final boolean continued;
        final int firstLine;
        final int lastLine;

        View(Page page, boolean continued, int firstLine, int lastLine) {
            this.page = page;
            this.continued = continued;
            this.firstLine = firstLine;
            this.lastLine = lastLine;
        }
    }

    private final List<Chapter> chapters = new ArrayList<>();
    private ItemStack hoveredShow;
    private final List<Page> pages = new ArrayList<>();
    private final List<View> views = new ArrayList<>();
    private final List<Integer> startOf = new ArrayList<>();
    private int spread;
    private GuiButton forward;
    private GuiButton back;
    private int mouseX;
    private int mouseY;

    public GuideBookScreen() {
        this.load();
        this.paginate();
        this.spread = this.clampSpread(lastSpread);
    }

    // ---------------------------------------------------------------- loading

    private void load() {
        try (IResource res = Minecraft.getMinecraft().getResourceManager().getResource(EduMod.id("guide/pages.json"))) {
            JsonObject root = new JsonParser().parse(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("chapters")) {
                for (JsonElement e : root.getAsJsonArray("chapters")) {
                    JsonObject c = e.getAsJsonObject();
                    this.chapters.add(new Chapter(c.get("label").getAsString(), c.get("page").getAsInt(), item(c.get("icon").getAsString(), 1, 0),
                        (int) c.get("color").getAsLong()));
                }
            }
            JsonArray arr = root.getAsJsonArray("pages");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                Page p = new Page();
                p.inputs = new ArrayList<>();
                if (o.has("inputs")) for (JsonElement c : o.getAsJsonArray("inputs")) p.inputs.add(c.isJsonNull() ? null : stack(c.getAsJsonObject()));
                p.outputs = new ArrayList<>();
                if (o.has("outputs")) for (JsonElement c : o.getAsJsonArray("outputs")) p.outputs.add(stack(c.getAsJsonObject()));
                p.kind = o.has("kind") ? o.get("kind").getAsString() : "page";
                p.title = o.get("title").getAsString();
                p.subtitle = o.has("subtitle") ? o.get("subtitle").getAsString() : null;
                p.station = o.has("station") ? item(o.get("station").getAsString(), 1, 0) : null;
                p.grid = o.has("grid") && o.get("grid").getAsBoolean();
                p.text = o.has("text") ? o.get("text").getAsString() : "";
                p.chapter = o.has("chapter") && o.get("chapter").getAsBoolean();
                p.icon = o.has("icon") ? item(o.get("icon").getAsString(), 1, 0) : null;
                p.show = shows(o);
                p.section = o.has("section") ? o.get("section").getAsInt() : -1;
                this.pages.add(p);
            }
        } catch (IOException | RuntimeException e) {
            EduMod.LOG.warn("Couldn't read the Education Edition guide book", e);
        }
    }

    private static List<ItemStack> shows(JsonObject o) {
        List<ItemStack> out = new ArrayList<>();
        if (!o.has("show")) return out;
        JsonElement e = o.get("show");
        if (e.isJsonArray()) for (JsonElement c : e.getAsJsonArray()) out.add(stack(c.getAsJsonObject()));
        else out.add(stack(e.getAsJsonObject()));
        return out;
    }

    private static ItemStack stack(JsonObject c) {
        ItemStack stack = item(c.get("id").getAsString(), c.has("count") ? c.get("count").getAsInt() : 1, c.has("data") ? c.get("data").getAsInt() : 0);
        if (c.has("potion")) {
            PotionType potion = PotionType.getPotionTypeForName(c.get("potion").getAsString());
            if (potion != null) PotionUtils.addPotionToItemStack(stack, potion);
        }
        return stack;
    }

    private static ItemStack item(String id, int count, int data) {
        Item item = Item.getByNameOrId(id);
        return new ItemStack(item == null ? Item.getItemFromBlock(net.minecraft.init.Blocks.BARRIER) : item, count, data);
    }

    private static FontRenderer fontOf() {
        return Minecraft.getMinecraft().fontRenderer;
    }

    private static List<String> split(String text, int width) {
        return text.isEmpty() ? Collections.emptyList() : fontOf().listFormattedStringToWidth(text, width);
    }

    /** Lays the guide out on pages: chapters always start on a left-hand page, and long notes carry on overleaf. */
    private void paginate() {
        for (Page p : this.pages) {
            if (p.chapter && this.views.size() % 2 == 1) this.views.add(new View(null, false, 0, 0));
            this.startOf.add(this.views.size());
            int lines = split(p.text, PAGE_W).size();
            int fit = Math.max(0, (TEXT_BOTTOM - this.layout(false, new View(p, false, 0, 0), 0, 0, null)) / 9 + 1);
            int shown = Math.min(lines, fit);
            this.views.add(new View(p, false, 0, shown));
            int contFit = Math.max(1, (TEXT_BOTTOM - this.layout(false, new View(p, true, 0, 0), 0, 0, null)) / 9 + 1);
            while (shown < lines) {
                int next = Math.min(lines, shown + contFit);
                this.views.add(new View(p, true, shown, next));
                shown = next;
            }
        }
        if (this.views.size() % 2 == 1) this.views.add(new View(null, false, 0, 0));
    }

    // ---------------------------------------------------------------- placement and navigation

    private int bookX() {
        return (this.width - BOOK_W) / 2 - 10;
    }

    private int bookY() {
        return Math.max(2, (this.height - BOOK_H - 24) / 2);
    }

    private int clampSpread(int s) {
        return Math.max(0, Math.min(s, this.views.size() - 2)) & ~1;
    }

    @Override
    public void initGui() {
        int bx = this.bookX();
        int by = this.bookY();
        this.buttonList.clear();
        this.buttonList.add(new GuiButton(0, (this.width - 200) / 2, by + BOOK_H + 4, 200, 20, I18n.format("gui.done")));
        this.back = new PageButton(1, bx + 14, by + BOOK_H - 27, false);
        this.forward = new PageButton(2, bx + BOOK_W - 37, by + BOOK_H - 27, true);
        this.buttonList.add(this.back);
        this.buttonList.add(this.forward);
        this.updateButtons();
    }

    /** vanilla's book page arrows */
    private static final class PageButton extends GuiButton {
        private final boolean next;

        PageButton(int id, int x, int y, boolean next) {
            super(id, x, y, 23, 13, "");
            this.next = next;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partial) {
            if (!this.visible) return;
            boolean hover = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            GuiUtil.blit(new ResourceLocation("textures/gui/book.png"), this.x, this.y, hover ? 23 : 0, this.next ? 192 : 205, 23, 13, 256, 256);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) this.mc.displayGuiScreen(null);
        else if (button.id == 1) this.turn(-2);
        else if (button.id == 2) this.turn(2);
    }

    private void turn(int by) {
        this.setSpread(this.spread + by);
    }

    private void showView(int view) {
        this.setSpread(view & ~1);
    }

    private void setSpread(int s) {
        this.spread = this.clampSpread(s);
        lastSpread = this.spread;
        this.updateButtons();
    }

    private void updateButtons() {
        if (this.forward == null) return;
        this.forward.visible = this.spread + 2 < this.views.size();
        this.back.visible = this.spread > 0;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        switch (key) {
            case Keyboard.KEY_PRIOR:
            case Keyboard.KEY_LEFT:
                this.turn(-2);
                return;
            case Keyboard.KEY_NEXT:
            case Keyboard.KEY_RIGHT:
                this.turn(2);
                return;
            case Keyboard.KEY_HOME:
                this.setSpread(0);
                return;
            default:
                super.keyTyped(c, key);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int dy = Mouse.getEventDWheel();
        if (dy != 0) this.turn(dy > 0 ? -2 : 2);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button == 0) {
            int tab = this.tabAt(mx, my);
            if (tab < 0) tab = this.contentsEntryAt(mx, my);
            if (tab >= 0) {
                this.showView(this.startOf.get(this.chapters.get(tab).page));
                this.mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return;
            }
        }
        super.mouseClicked(mx, my, button);
    }

    // ---------------------------------------------------------------- bookmarks

    private int openSection() {
        for (int i = this.spread; i <= this.spread + 1 && i < this.views.size(); i++) {
            Page p = this.views.get(i).page;
            if (p != null) return p.section;
        }
        return -1;
    }

    private int tabX(int i) {
        return this.bookX() + BOOK_W - 4;
    }

    private int tabY(int i) {
        return this.bookY() + 10 + i * TAB_STEP;
    }

    private int tabW(int i) {
        return i == this.openSection() ? 26 : 22;
    }

    private int tabAt(int mx, int my) {
        for (int i = 0; i < this.chapters.size(); i++) {
            int x = this.tabX(i) + 4;
            int y = this.tabY(i);
            if (mx >= x && mx < this.tabX(i) + this.tabW(i) && my >= y && my < y + TAB_H) return i;
        }
        return -1;
    }

    private static int darker(int color, float f) {
        int r = (int) (((color >> 16) & 0xFF) * f);
        int g = (int) (((color >> 8) & 0xFF) * f);
        int b = (int) ((color & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int lighter(int color, float f) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        r += (int) ((255 - r) * f);
        g += (int) ((255 - g) * f);
        b += (int) ((255 - b) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void drawTabs() {
        for (int i = 0; i < this.chapters.size(); i++) {
            int c = this.chapters.get(i).color;
            int x0 = this.tabX(i);
            int x1 = x0 + this.tabW(i);
            int y0 = this.tabY(i);
            int y1 = y0 + TAB_H;
            GuiUtil.fill(x0, y0, x1, y1, darker(c, 0.45F));
            GuiUtil.fill(x0, y0 + 1, x1 - 1, y1 - 1, 0xFF000000 | c);
            GuiUtil.fill(x0, y0 + 1, x1 - 1, y0 + 2, lighter(c, 0.35F));
            GuiUtil.fill(x1 - 2, y0 + 2, x1 - 1, y1 - 1, darker(c, 0.75F));
            GuiUtil.fill(x0, y1 - 2, x1 - 1, y1 - 1, darker(c, 0.75F));
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.drawDefaultBackground();
        // bookmarks first, so the book's cover sits over their inner ends
        this.drawTabs();
        GuiUtil.blit(BOOK, this.bookX(), this.bookY(), 0, 0, BOOK_W, BOOK_H, 512, 256);
        super.drawScreen(mouseX, mouseY, partial);
        if (this.views.isEmpty()) return;
        int bx = this.bookX();
        int by = this.bookY();
        List<Slot> slots = new ArrayList<>();
        this.hoveredShow = null;
        for (int side = 0; side < 2; side++) {
            int index = this.spread + side;
            if (index >= this.views.size()) break;
            int x0 = bx + (side == 0 ? LEFT_PAGE_X : RIGHT_PAGE_X);
            View v = this.views.get(index);
            if (v.page != null) {
                int y = this.layout(true, v, x0, by, slots);
                List<String> lines = split(v.page.text, PAGE_W);
                for (int i = v.firstLine; i < Math.min(v.lastLine, lines.size()); i++) {
                    this.fontRenderer.drawString(lines.get(i), x0, y, TEXT);
                    y += 9;
                }
            }
            if (index > 0) {
                String num = String.valueOf(index + 1);
                this.fontRenderer.drawString(num, x0 + (PAGE_W - this.fontRenderer.getStringWidth(num)) / 2, by + BOOK_H - 24, SOFT);
            }
        }
        int hoveredTab = this.tabAt(mouseX, mouseY);
        for (int i = 0; i < this.chapters.size(); i++) {
            GuiUtil.item(this.chapters.get(i).icon, this.tabX(i) + (this.tabW(i) - 16) / 2 + 2, this.tabY(i) + 2);
        }
        ItemStack hovered = null;
        for (Slot s : slots) {
            GuiUtil.item(s.stack, s.x, s.y);
            if (mouseX >= s.x - 1 && mouseX < s.x + 17 && mouseY >= s.y - 1 && mouseY < s.y + 17) {
                hovered = s.stack;
                GlStateManager.disableDepth();
                GuiUtil.fill(s.x, s.y, s.x + 16, s.y + 16, 0x80FFFFFF);
                GlStateManager.enableDepth();
            }
        }
        if (hovered == null) hovered = this.hoveredShow;
        if (hovered != null) {
            this.renderToolTip(hovered, mouseX, mouseY);
        } else if (hoveredTab >= 0) {
            GuiUtil.tooltip(this, this.chapters.get(hoveredTab).label, mouseX, mouseY);
        }
    }

    private void centered(boolean draw, String line, int x0, int y, int color) {
        if (draw) this.fontRenderer.drawString(line, x0 + (PAGE_W - this.fontRenderer.getStringWidth(line)) / 2, y, color);
    }

    /** text drawn bigger, centred on the page */
    private void bigText(boolean draw, String text, int x0, int y, float scale, int color) {
        if (!draw) return;
        // a title too wide for the page at this size is drawn smaller, so it stays on the page
        scale = Math.min(scale, (float) PAGE_W / Math.max(1, this.fontRenderer.getStringWidth(text)));
        GlStateManager.pushMatrix();
        GlStateManager.translate(x0 + PAGE_W / 2.0F - this.fontRenderer.getStringWidth(text) * scale / 2.0F, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        this.fontRenderer.drawString(text, 0, 0, color & 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    /** an item drawn bigger */
    private static void bigItem(boolean draw, ItemStack stack, float x, float y, float scale) {
        if (!draw) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GuiUtil.item(stack, 0, 0);
        GlStateManager.popMatrix();
    }

    private static void slot(boolean draw, int x, int y) {
        if (draw) GuiUtil.blit(SLOT_TEXTURE, x, y, 7, 17, 18, 18, 256, 256);
    }

    private int sectionColor(Page p) {
        return p.section >= 0 && p.section < this.chapters.size() ? 0xFF000000 | this.chapters.get(p.section).color : TEAL;
    }

    private int contentsEntryAt(int mx, int my) {
        for (int side = 0; side < 2; side++) {
            int index = this.spread + side;
            if (index >= this.views.size()) break;
            View v = this.views.get(index);
            if (v.page == null || v.continued || !v.page.kind.equals("contents")) continue;
            int x0 = this.bookX() + (side == 0 ? LEFT_PAGE_X : RIGHT_PAGE_X);
            for (int i = 0; i < this.chapters.size(); i++) {
                int y = this.bookY() + CONTENTS_TOP + i * CONTENTS_STEP;
                if (mx >= x0 && mx < x0 + PAGE_W && my >= y && my < y + 16) return i;
            }
        }
        return -1;
    }

    /**
     * Draws a page's heading and recipe (or just measures it when {@code draw} is false).
     * @return where the page's notes start
     */
    private int layout(boolean draw, View v, int x0, int by, List<Slot> slots) {
        Page p = v.page;
        int y = by + CONTENT_TOP;
        if (p == null) return y;
        FontRenderer font = fontOf();
        int color = this.sectionColor(p);

        if (p.kind.equals("cover") && !v.continued) {
            if (p.icon != null) bigItem(draw, p.icon, x0 + PAGE_W / 2.0F - 24.0F, y + 10, 3.0F);
            y += 10 + 48 + 10;
            this.bigText(draw, TextFormatting.BOLD + p.title, x0, y, 1.5F, TEAL);
            y += 16;
            if (draw) {
                String sub = "Guide Book";
                font.drawString(sub, x0 + (PAGE_W - font.getStringWidth(sub)) / 2, y, SOFT);
                GuiUtil.fill(x0 + 18, y + 13, x0 + PAGE_W - 18, y + 14, TEAL);
            }
            return y + 22;
        }

        if (p.kind.equals("contents") && !v.continued) {
            this.bigText(draw, TextFormatting.BOLD + p.title, x0, y + 2, 1.5F, TEAL);
            if (draw) {
                GuiUtil.fill(x0, y + 17, x0 + PAGE_W, y + 18, TEAL);
                int hovered = this.contentsEntryAt(this.mouseX, this.mouseY);
                for (int i = 0; i < this.chapters.size(); i++) {
                    Chapter c = this.chapters.get(i);
                    int ly = by + CONTENTS_TOP + i * CONTENTS_STEP;
                    if (i == hovered) GuiUtil.fill(x0 - 2, ly - 1, x0 + PAGE_W + 2, ly + 17, (c.color & 0x00FFFFFF) | 0x30000000);
                    GuiUtil.item(c.icon, x0, ly);
                    font.drawString((i == hovered ? TextFormatting.UNDERLINE : "") + c.label, x0 + 20, ly + 4, darker(c.color, 0.8F) & 0xFFFFFF);
                    String num = String.valueOf(this.startOf.get(c.page) + 1);
                    font.drawString(num, x0 + PAGE_W - font.getStringWidth(num), ly + 4, SOFT);
                }
            }
            return by + TEXT_BOTTOM + 9;
        }

        if (p.chapter && !v.continued) {
            // a chapter's first page: its icon, big title and a coloured rule
            if (p.icon != null) bigItem(draw, p.icon, x0 + PAGE_W / 2.0F - 16.0F, y + 4, 2.0F);
            y += 4 + 32 + 6;
            for (String line : font.listFormattedStringToWidth(TextFormatting.BOLD + p.title, (int) (PAGE_W / 1.5F))) {
                if (draw) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x0 + PAGE_W / 2.0F - font.getStringWidth(line) * 0.75F, y, 0.0F);
                    GlStateManager.scale(1.5F, 1.5F, 1.0F);
                    font.drawString(line, 0, 0, darker(color, 0.85F) & 0xFFFFFF);
                    GlStateManager.popMatrix();
                }
                y += 14;
            }
            if (draw) {
                GuiUtil.fill(x0 + 8, y + 1, x0 + PAGE_W - 8, y + 2, color);
                GuiUtil.fill(x0 + PAGE_W / 2 - 2, y, x0 + PAGE_W / 2 + 2, y + 3, color);
            }
            return y + 9;
        }

        // a normal page: the chapter's name in its colour, the title, and a rule
        if (p.section >= 0 && p.section < this.chapters.size() && draw) {
            String chapterName = this.chapters.get(p.section).label.toUpperCase(Locale.ROOT);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x0, y, 0.0F);
            GlStateManager.scale(0.75F, 0.75F, 1.0F);
            font.drawString(chapterName, 0, 0, color & 0xFFFFFF);
            GlStateManager.popMatrix();
        }
        y += 9;
        String titleText = v.continued ? p.title + " (cont.)" : p.title;
        for (String line : font.listFormattedStringToWidth(TextFormatting.BOLD + titleText, PAGE_W)) {
            if (draw) font.drawString(line, x0, y, TEXT);
            y += 10;
        }
        if (draw) GuiUtil.fill(x0, y, x0 + PAGE_W, y + 1, color);
        y += 4;
        if (v.continued) return y;
        if (p.subtitle != null) {
            for (String line : font.listFormattedStringToWidth(p.subtitle, PAGE_W)) {
                this.centered(draw, line, x0, y, SOFT);
                y += 9;
            }
            y += 1;
        }

        if (!p.show.isEmpty()) {
            // the items the page is about, shown big in framed boxes
            y += 2;
            int n = p.show.size();
            int gap = 4;
            int sx0 = x0 + (PAGE_W - (n * 36 + (n - 1) * gap)) / 2;
            for (int i = 0; i < n; i++) {
                int sx = sx0 + i * (36 + gap);
                if (draw) {
                    GuiUtil.fill(sx - 1, y - 1, sx + 37, y + 37, darker(color, 0.6F));
                    GuiUtil.fill(sx, y, sx + 36, y + 36, lighter(color, 0.75F));
                    bigItem(true, p.show.get(i), sx + 2, y + 2, 2.0F);
                }
                if (slots != null && this.mouseX >= sx && this.mouseX < sx + 36 && this.mouseY >= y && this.mouseY < y + 36) {
                    this.hoveredShow = p.show.get(i);
                }
            }
            return y + 36 + 6;
        }

        if (p.inputs.isEmpty() && p.outputs.isEmpty()) return y + 2;
        if (p.station != null) {
            for (String line : font.listFormattedStringToWidth(I18n.format("guide.edu.made_in", p.station.getDisplayName()), PAGE_W)) {
                this.centered(draw, line, x0, y, SOFT);
                y += 9;
            }
        }
        y += 3;
        List<ItemStack> inputs = p.inputs;
        if (inputs.isEmpty() && p.station != null) inputs = Collections.singletonList(p.station);
        int inCols = p.grid ? 3 : Math.min(3, Math.max(1, inputs.size()));
        int inRows = p.grid ? 3 : (inputs.size() + inCols - 1) / inCols;
        int outCols = Math.min(3, Math.max(1, p.outputs.size()));
        int outRows = (p.outputs.size() + outCols - 1) / outCols;
        int width = inCols * 18 + 4 + 22 + 4 + outCols * 18;
        int height = Math.max(inRows, outRows) * 18;
        int bxr = x0 + (PAGE_W - width) / 2;
        int inY = y + (height - inRows * 18) / 2;
        int inSlots = p.grid ? 9 : inputs.size();
        for (int i = 0; i < inSlots; i++) {
            int sx = bxr + (i % inCols) * 18;
            int sy = inY + (i / inCols) * 18;
            slot(draw, sx, sy);
            ItemStack s = i < inputs.size() ? inputs.get(i) : null;
            if (s != null && slots != null) slots.add(new Slot(sx + 1, sy + 1, s));
        }
        int ax = bxr + inCols * 18 + 4;
        if (draw) GuiUtil.blit(ARROW_TEXTURE, ax, y + (height - 15) / 2, 90, 35, 22, 15, 256, 256);
        int ox = ax + 22 + 4;
        int outY = y + (height - outRows * 18) / 2;
        for (int i = 0; i < p.outputs.size(); i++) {
            int sx = ox + (i % outCols) * 18;
            int sy = outY + (i / outCols) * 18;
            slot(draw, sx, sy);
            if (slots != null) slots.add(new Slot(sx + 1, sy + 1, p.outputs.get(i)));
        }
        return y + height + 6;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

}
