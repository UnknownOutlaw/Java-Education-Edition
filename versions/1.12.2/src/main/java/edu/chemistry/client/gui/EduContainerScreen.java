package edu.chemistry.client.gui;

import edu.chemistry.menu.EduMenu;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiButtonImage;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;

/** A chemistry table's screen: a 256x256 background picture, the title, and (for two tables) the recipe book. */
public abstract class EduContainerScreen<T extends EduMenu> extends GuiContainer {
    /** Java's container title colour */
    public static final int TITLE_COLOR = 0x404040;
    private static final int BOOK_BUTTON = 800;
    protected final T menu;
    protected final ResourceLocation texture;
    protected final String title;
    protected int titleY = 6;
    protected int inventoryLabelX = 8;
    protected int inventoryLabelY;

    protected EduContainerScreen(T menu, String titleKey, ResourceLocation texture, int width, int height) {
        super(menu);
        this.menu = menu;
        this.texture = texture;
        this.title = I18n.format(titleKey);
        this.xSize = width;
        this.ySize = height;
        this.inventoryLabelY = height - 94;
    }

    /** the compound creator and lab table have a recipe book; the other tables return null */
    protected StationRecipeBook recipeBook() {
        return null;
    }

    /** where the recipe book's toggle button sits, relative to the table's top-left corner */
    protected int[] recipeButtonPos() {
        return new int[] {5, 20};
    }

    /** the table's crafting grid slots, in recipe order (used for the book's ghost ingredients) */
    protected List<Slot> gridSlots() {
        return Collections.emptyList();
    }

    /** the table's output slot, or null */
    protected Slot resultSlot() {
        return null;
    }

    /** screen areas outside the table covered by its recipe book, as {x, y, width, height} (JEI keeps clear of them) */
    public List<int[]> extraAreas() {
        StationRecipeBook book = this.recipeBook();
        if (book == null || !book.isOpen()) return Collections.emptyList();
        int xo = StationRecipeBook.bookX(this.width);
        int yo = StationRecipeBook.bookY(this.height);
        return java.util.Arrays.asList(new int[] {xo, yo, StationRecipeBook.WIDTH, StationRecipeBook.HEIGHT}, new int[] {xo - 32, yo + 3, 35, 27});
    }

    @Override
    public void initGui() {
        super.initGui();
        StationRecipeBook book = this.recipeBook();
        if (book == null) return;
        if (book.isOpen()) {
            // same place the crafting table moves to when its recipe book is open
            this.guiLeft = book.shiftedLeft(this.width, this.xSize);
            book.init(this.fontRenderer, this.width, this.height);
        }
        int[] p = this.recipeButtonPos();
        this.buttonList.add(new GuiButtonImage(BOOK_BUTTON, this.guiLeft + p[0], this.guiTop + p[1], 20, 18, 0, 168, 19, StationRecipeBook.BUTTON));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == BOOK_BUTTON && this.recipeBook() != null) {
            this.recipeBook().toggle();
            this.buttonList.clear();
            this.initGui();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partial);
        StationRecipeBook book = this.recipeBook();
        if (book != null && book.isOpen()) book.render(this, this.fontRenderer, this.width, this.height, mouseX, mouseY);
        this.renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        GuiUtil.blit(this.texture, this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize, 256, 256);
    }

    /** the book's ghost ingredients go over the table's slots */
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        this.drawLabels(mouseX, mouseY);
        StationRecipeBook book = this.recipeBook();
        if (book != null && book.isOpen()) book.renderGhosts(0, 0, this.gridSlots());
    }

    protected void drawLabels(int mouseX, int mouseY) {
        this.drawTitle();
        this.fontRenderer.drawString(this.mc.player.inventory.getDisplayName().getUnformattedText(), this.inventoryLabelX, this.inventoryLabelY, TITLE_COLOR);
    }

    /** title centred over the panel, flat (no shadow) like vanilla container titles */
    protected void drawTitle() {
        this.fontRenderer.drawString(this.title, (this.xSize - this.fontRenderer.getStringWidth(this.title)) / 2, this.titleY, TITLE_COLOR);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        StationRecipeBook book = this.recipeBook();
        if (book != null && book.isOpen() && book.click(mx, my, button, this.width, this.height, this.menu, this.gridSlots(), this.resultSlot())) {
            return;
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected boolean hasClickedOutside(int mx, int my, int left, int top) {
        StationRecipeBook book = this.recipeBook();
        if (book != null && book.isOpen() && book.contains(mx, my, this.width, this.height)) return false;
        return super.hasClickedOutside(mx, my, left, top);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        StationRecipeBook book = this.recipeBook();
        // typing in the search box shouldn't close the table (E) or swap hotbar items (1-9)
        if (book != null && book.isOpen() && book.keyTyped(c, key)) return;
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        StationRecipeBook book = this.recipeBook();
        if (book != null && book.isOpen()) book.tick();
    }

    protected void blit(int x, int y, int u, int v, int w, int h) {
        GuiUtil.blit(this.texture, x, y, u, v, w, h, 256, 256);
    }

    /** presses a menu button: the client's copy of the menu does it too, so the screen updates straight away */
    protected void sendButton(int id) {
        this.menu.pressButton(id);
    }
}
