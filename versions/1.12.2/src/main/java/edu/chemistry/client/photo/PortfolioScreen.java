package edu.chemistry.client.photo;

import edu.chemistry.EduMod;
import edu.chemistry.client.gui.GuiUtil;
import edu.chemistry.client.gui.MultiLineTextBox;
import edu.chemistry.network.EduNetwork;
import edu.chemistry.photo.PhotoNetwork;
import edu.chemistry.photo.Photos;
import edu.chemistry.registry.EduItems;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import org.lwjgl.input.Keyboard;

/**
 * Education's portfolio: an open book showing two pictures at a time, each with its page number, a caption you can
 * edit, a trash button and a "save as photo" button; page arrows in the bottom corners; "Add Photo" and "Export
 * Portfolio" underneath. Add Photo shows the photo items in your inventory to pick from.
 */
public class PortfolioScreen extends GuiScreen {
    private static final int BOOK_W = 320;
    private static final int BOOK_H = 207;
    private static final int PICK_W = 225;
    private static final int PICK_H = 231;
    private static final int TEXT = 0xBBA286;

    static ResourceLocation ui(String name) {
        return EduMod.id("textures/gui/portfolio/" + name + ".png");
    }

    private final PortfolioStore store = PortfolioStore.current();
    private int spread;
    private boolean picking;
    private int bookX;
    private int bookY;
    private final List<MultiLineTextBox> captions = new ArrayList<>();
    private final List<PortfolioStore.Photo> captionPhotos = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final List<int[]> picks = new ArrayList<>();

    private List<PortfolioStore.Photo> photos() {
        return this.store.photos();
    }

    private int action(Runnable r) {
        this.actions.add(r);
        return this.actions.size() - 1;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.actions.clear();
        this.captions.clear();
        this.captionPhotos.clear();
        this.picks.clear();
        this.bookX = (this.width - BOOK_W) / 2;
        this.bookY = Math.max(4, (this.height - BOOK_H - 26) / 2);
        if (this.picking) {
            this.initPick();
            return;
        }
        int spreads = Math.max(1, (this.photos().size() + 1) / 2);
        this.spread = Math.min(this.spread, spreads - 1);
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.photos().size()) continue;
            PortfolioStore.Photo p = this.photos().get(index);
            int px = this.bookX + side * (BOOK_W / 2);
            int squareX = px + 20;
            int squareY = this.bookY + 41;
            MultiLineTextBox caption = new MultiLineTextBox(this.fontRenderer, squareX + 9, squareY + 120 - 24, 102, 26, 0xFF000000 | TEXT, false, false);
            caption.setMaxLength(1000);
            caption.setPlaceholder(I18n.format("portfolioScreen.caption"));
            caption.setText(p.caption);
            this.captions.add(caption);
            this.captionPhotos.add(p);
            // trash and "save as photo" sit next to each other near the bottom of the page
            int trashX = side == 0 ? this.bookX + Math.round(BOOK_W * 0.22F) - 9 : this.bookX + BOOK_W - Math.round(BOOK_W * 0.28F) + 9 - 18;
            int convertX = side == 0 ? this.bookX + Math.round(BOOK_W * 0.28F) - 9 : this.bookX + BOOK_W - Math.round(BOOK_W * 0.22F) + 9 - 18;
            int by = this.bookY + BOOK_H - 11 - 18;
            this.buttonList.add(new IconButton(this.action(() -> {
                this.store.remove(p);
                this.initGui();
            }), trashX, by, 18, 18, "book_trash_default", "trash_hover", 16, 16, I18n.format("gui.edu.portfolio.delete")));
            this.buttonList.add(new IconButton(this.action(() -> this.toPhotoItem(p)), convertX, by + 2, 18, 17, "portfolio_convertpicture_default",
                "portfolio_convertpicture_hover", 18, 17, I18n.format("gui.edu.portfolio.to_photo")));
        }
        if (this.spread > 0) {
            this.buttonList.add(new IconButton(this.action(() -> {
                this.spread--;
                this.initGui();
            }), this.bookX + 6, this.bookY + BOOK_H - 8 - 24, 24, 24, "portfolio_pageleft_default", "portfolio_pageleft_hover", 24, 24,
                I18n.format("spectatorMenu.previous_page")));
        }
        if (this.spread < spreads - 1) {
            this.buttonList.add(new IconButton(this.action(() -> {
                this.spread++;
                this.initGui();
            }), this.bookX + BOOK_W - 6 - 24, this.bookY + BOOK_H - 8 - 24, 24, 24, "portfolio_pageright_default", "portfolio_pageright_hover",
                24, 24, I18n.format("spectatorMenu.next_page")));
        }
        int c = this.width / 2;
        int by = this.bookY + BOOK_H + 4;
        this.buttonList.add(new GuiButton(this.action(() -> {
            this.store.save();
            this.picking = true;
            this.initGui();
        }), c - 72 - 55, by, 110, 20, I18n.format("portfolioScreen.addPhoto")));
        GuiButton export = new GuiButton(this.action(this::export), c + 72 - 55, by, 110, 20, I18n.format("portfolioScreen.export"));
        export.visible = !this.photos().isEmpty();
        this.buttonList.add(export);
        this.buttonList.add(new IconButton(this.action(() -> this.mc.displayGuiScreen(null)), this.bookX + BOOK_W - 16, this.bookY + 2, 14, 14,
            "close_button_default", "close_button_hover", 15, 15, I18n.format("gui.done")));
    }

    /** the inventory's photo items, by slot */
    private List<Integer> inventoryPhotos() {
        List<Integer> out = new ArrayList<>();
        if (this.mc.player == null) return out;
        for (int i = 0; i < this.mc.player.inventory.getSizeInventory(); i++) {
            ItemStack s = this.mc.player.inventory.getStackInSlot(i);
            if (s.getItem() == EduItems.PHOTO && Photos.image(s) != null) out.add(i);
        }
        return out;
    }

    private void initPick() {
        int px = (this.width - PICK_W) / 2;
        int py = Math.max(4, (this.height - PICK_H) / 2);
        List<Integer> photos = this.inventoryPhotos();
        for (int k = 0; k < photos.size() && k < 4; k++) {
            int slot = photos.get(k);
            this.picks.add(new int[] {px + 8 + (k % 2) * 104 + 2, py + 30 + (k / 2) * 100, slot});
        }
        this.buttonList.add(new IconButton(this.action(() -> {
            this.picking = false;
            this.initGui();
        }), px + PICK_W - 16, py + 2, 14, 14, "close_button_default", "close_button_hover", 15, 15, I18n.format("gui.back")));
    }

    private void pick(int slot) {
        ItemStack stack = this.mc.player.inventory.getStackInSlot(slot);
        byte[] image = Photos.image(stack);
        if (image == null) return;
        this.store.add(image, Photos.caption(stack));
        EduNetwork.toServer(PhotoNetwork.TAKE, PhotoNetwork.take(slot, Photos.id(stack)));
        this.picking = false;
        this.spread = Math.max(0, (this.photos().size() - 1) / 2);
        this.initGui();
    }

    /** the clearest copies a photo item can carry, tried in turn until one fits */
    private static final int[][] PHOTO_ITEM_COPIES = {{1024, 92}, {768, 92}, {640, 90}, {512, 88}, {512, 80}, {384, 80}};

    /** turns a portfolio picture into a photo item in your inventory (and takes it out of the portfolio) */
    private void toPhotoItem(PortfolioStore.Photo p) {
        try {
            BufferedImage img = PhotoCodec.decode(this.store.bytes(p));
            byte[] data = null;
            try {
                for (int[] copy : PHOTO_ITEM_COPIES) {
                    byte[] jpeg = PhotoCodec.jpeg(img, copy[0], copy[1] / 100.0F);
                    if (jpeg.length <= Photos.MAX_BYTES) {
                        data = jpeg;
                        break;
                    }
                }
            } catch (IOException e) {
                EduMod.LOG.warn("Couldn't write a JPEG photo; saving a smaller PNG instead", e);
            }
            if (data == null) {
                for (int size : new int[] {256, 128}) {
                    byte[] png = PhotoCodec.png(img, size);
                    if (png.length <= Photos.MAX_BYTES) {
                        data = png;
                        break;
                    }
                }
            }
            if (data == null) {
                EduMod.LOG.warn("Couldn't make a photo item: the picture is too big to carry");
                return;
            }
            EduNetwork.toServer(PhotoNetwork.UPLOAD, PhotoNetwork.upload(p.id, data, p.caption));
            this.store.remove(p);
            this.initGui();
        } catch (IOException e) {
            EduMod.LOG.warn("Couldn't make a photo item", e);
        }
    }

    private void export() {
        this.saveCaptions();
        Path out = this.mc.gameDir.toPath().resolve("screenshots")
            .resolve("portfolio-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".pdf");
        try {
            PdfExport.export(this.store, out);
            if (this.mc.player != null) {
                TextComponentString file = new TextComponentString(out.getFileName().toString());
                file.getStyle().setUnderlined(true).setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, out.toAbsolutePath().toString()));
                this.mc.player.sendMessage(new TextComponentTranslation("message.edu.portfolio_exported", file));
            }
        } catch (IOException e) {
            EduMod.LOG.warn("Couldn't export the portfolio", e);
            if (this.mc.player != null) {
                TextComponentTranslation text = new TextComponentTranslation("message.edu.portfolio_export_failed");
                text.getStyle().setColor(TextFormatting.RED);
                this.mc.player.sendMessage(text);
            }
        }
    }

    private void saveCaptions() {
        for (int i = 0; i < this.captions.size(); i++) this.captionPhotos.get(i).caption = this.captions.get(i).getText();
        this.store.save();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        this.saveCaptions();
        if (button.id >= 0 && button.id < this.actions.size()) this.actions.get(button.id).run();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (MultiLineTextBox box : this.captions) box.mouseClicked(mx, my, button);
        if (this.picking && button == 0) {
            for (int[] p : this.picks) {
                if (GuiUtil.in(mx, my, p[0], p[1], 100, 100)) {
                    this.pick(p[2]);
                    return;
                }
            }
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        for (MultiLineTextBox box : this.captions) {
            if (box.isFocused() && key != Keyboard.KEY_ESCAPE) {
                box.keyTyped(c, key);
                return;
            }
        }
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        for (MultiLineTextBox box : this.captions) box.tick();
    }

    // ------------------------------------------------------------------ drawing

    static void blit(String tex, int x, int y, int w, int h, int texW, int texH) {
        GuiUtil.blitScaled(ui(tex), x, y, 0, 0, texW, texH, w, h, texW, texH);
    }

    private static void part(ResourceLocation t, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, 42, 42);
    }

    /** Bedrock's book_frame nine-slice (42 x 42, 21 px corners) */
    static void frame(int x, int y, int w, int h) {
        ResourceLocation t = ui("book_frame");
        GuiUtil.bind(t);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        int c = 21;
        part(t, x, y, c, c, 0, 0, c, c);
        part(t, x + w - c, y, c, c, 21, 0, c, c);
        part(t, x, y + h - c, c, c, 0, 21, c, c);
        part(t, x + w - c, y + h - c, c, c, 21, 21, c, c);
        part(t, x + c, y, w - 2 * c, c, 20, 0, 2, c);
        part(t, x + c, y + h - c, w - 2 * c, c, 20, 21, 2, c);
        part(t, x, y + c, c, h - 2 * c, 0, 20, c, 2);
        part(t, x + w - c, y + c, c, h - 2 * c, 21, 20, c, 2);
        part(t, x + c, y + c, w - 2 * c, h - 2 * c, 20, 20, 2, 2);
    }

    /** a picture fitted (keeping its shape) into the box, with Bedrock's photo corners */
    static void picture(ResourceLocation tex, int x, int y, int w, int h, boolean corners) {
        int[] size = PortfolioStore.size(tex);
        float scale = Math.min(w / (float) size[0], h / (float) size[1]);
        int dw = Math.round(size[0] * scale);
        int dh = Math.round(size[1] * scale);
        int dx = x + (w - dw) / 2;
        GuiUtil.blitScaled(tex, dx, y, 0, 0, size[0], size[1], dw, dh, size[0], size[1]);
        if (corners) {
            blit("photo_corner_tl", dx - 1, y - 1, 10, 10, 19, 19);
            blit("photo_corner_tr", dx + dw - 9, y - 1, 10, 10, 19, 19);
            blit("photo_corner_bl", dx - 1, y + dh - 9, 10, 10, 19, 19);
            blit("photo_corner_br", dx + dw - 9, y + dh - 9, 10, 10, 19, 19);
        }
    }

    private void centred(String text, int x, int y) {
        this.fontRenderer.drawString(text, x - this.fontRenderer.getStringWidth(text) / 2, y, TEXT);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        if (this.picking) {
            int px = (this.width - PICK_W) / 2;
            int py = Math.max(4, (this.height - PICK_H) / 2);
            frame(px, py, PICK_W, PICK_H);
            this.centred(I18n.format("book.headerInventory"), px + PICK_W / 2, py + 12);
            for (int[] p : this.picks) {
                if (GuiUtil.in(mouseX, mouseY, p[0], p[1], 100, 100)) GuiUtil.fill(p[0], p[1], p[0] + 100, p[1] + 100, 0x40000000);
                ItemStack stack = this.mc.player.inventory.getStackInSlot(p[2]);
                byte[] image = Photos.image(stack);
                ResourceLocation tex = image == null ? null : PortfolioStore.register("item/" + Photos.id(stack), image);
                if (tex != null) picture(tex, p[0] + 4, p[1] + 4, 92, 92, true);
            }
            if (this.inventoryPhotos().isEmpty()) {
                List<String> lines = this.fontRenderer.listFormattedStringToWidth(I18n.format("portfolioScreen.noInventory"), PICK_W / 2);
                for (int i = 0; i < lines.size(); i++) this.centred(lines.get(i), px + PICK_W / 2, py + PICK_H / 2 - lines.size() * 5 + i * 10);
            }
            super.drawScreen(mouseX, mouseY, partial);
            this.tooltips(mouseX, mouseY);
            return;
        }
        frame(this.bookX, this.bookY, BOOK_W, BOOK_H);
        // binding down the middle, spine caps top and bottom
        int mid = this.bookX + BOOK_W / 2;
        GuiUtil.blitScaled(ui("book_binding"), mid - 2, this.bookY + 7, 0, 0, 5, 2, 5, BOOK_H - 7, 5, 2);
        GuiUtil.blitScaled(ui("book_spine"), mid - 3, this.bookY + 1, 0, 0, 8, 1, 7, 6, 8, 1);
        GuiUtil.blitScaled(ui("book_spine"), mid - 3, this.bookY + BOOK_H - 7, 0, 0, 8, 1, 7, 6, 8, 1);
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.photos().size()) continue;
            ResourceLocation tex = this.store.texture(this.photos().get(index));
            if (tex != null) picture(tex, this.bookX + side * (BOOK_W / 2) + 20, this.bookY + 41, 120, 120 - 28, true);
            this.centred(I18n.format("portfolioScreen.page", index + 1), this.bookX + side * (BOOK_W / 2) + BOOK_W / 4, this.bookY + BOOK_H / 2 - 88);
        }
        if (this.photos().isEmpty()) {
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(I18n.format("portfolioScreen.nopics0"), BOOK_W / 4);
            for (int i = 0; i < lines.size(); i++) this.centred(lines.get(i), this.bookX + BOOK_W / 4, this.bookY + BOOK_H / 2 - lines.size() * 5 + i * 10);
        }
        for (MultiLineTextBox box : this.captions) box.draw();
        super.drawScreen(mouseX, mouseY, partial);
        this.tooltips(mouseX, mouseY);
    }

    private void tooltips(int mouseX, int mouseY) {
        for (GuiButton b : this.buttonList) {
            if (b instanceof IconButton && b.visible && b.isMouseOver()) GuiUtil.tooltip(this, ((IconButton) b).name, mouseX, mouseY);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.saveCaptions();
    }

    /** a button drawn with Bedrock's default and hover images */
    static final class IconButton extends GuiButton {
        private final String normal;
        private final String hover;
        private final int texW;
        private final int texH;
        final String name;

        IconButton(int id, int x, int y, int w, int h, String normal, String hover, int texW, int texH, String name) {
            super(id, x, y, w, h, "");
            this.normal = normal;
            this.hover = hover;
            this.texW = texW;
            this.texH = texH;
            this.name = name;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partial) {
            if (!this.visible) return;
            this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            blit(this.hovered ? this.hover : this.normal, this.x, this.y, this.width, this.height, this.texW, this.texH);
        }
    }
}
