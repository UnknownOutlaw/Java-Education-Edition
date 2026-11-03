package edu.chemistry.client.gui;

import edu.chemistry.menu.EduMenu;
import edu.chemistry.recipe.StationPlacement;
import edu.chemistry.recipe.StationRecipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

/**
 * The compound creator / lab table recipe book, laid out like the crafting table's: the book beside the table (the
 * table slides right), a search box, the "showing craftable / all" filter, a tab on the left, five by four recipe
 * buttons and the page arrows. Clicking a recipe you can make moves the ingredients in; clicking one you can't make
 * shows ghost ingredients in the table, like vanilla.
 */
public class StationRecipeBook {
    public static final int WIDTH = 147;
    public static final int HEIGHT = 166;
    private static final int COLS = 5;
    private static final int ROWS = 4;
    public static final ResourceLocation TEXTURE = new ResourceLocation("textures/gui/recipe_book.png");
    /** the green book button lives on the crafting table's picture */
    public static final ResourceLocation BUTTON = new ResourceLocation("textures/gui/container/crafting_table.png");

    /** open / filtering are remembered per table, like the vanilla book */
    private static final Map<String, Boolean> OPEN = new HashMap<>();
    private static final Map<String, Boolean> FILTERING = new HashMap<>();

    private final StationRecipe.Station station;
    private int page;
    private GuiTextField search;
    private String lastSearch = "";
    /** ghost ingredients shown in the table after clicking a recipe you can't make: slot -> item */
    private final Map<Slot, ItemStack> ghosts = new LinkedHashMap<>();
    private Slot ghostResultSlot;
    private ItemStack ghostResult = ItemStack.EMPTY;

    public StationRecipeBook(StationRecipe.Station station) {
        this.station = station;
    }

    public boolean isOpen() {
        Boolean b = OPEN.get(this.station.name);
        return b != null && b;
    }

    public void toggle() {
        OPEN.put(this.station.name, !this.isOpen());
        this.clearGhosts();
    }

    private boolean filtering() {
        Boolean b = FILTERING.get(this.station.name);
        return b != null && b;
    }

    private static boolean tooNarrow(int width) {
        return width < 379;
    }

    /** the crafting table's formula for where the table sits while the book is open */
    public int shiftedLeft(int screenWidth, int xSize) {
        return tooNarrow(screenWidth) ? (screenWidth - xSize) / 2 : 177 + (screenWidth - xSize - 200) / 2;
    }

    public static int bookX(int screenWidth) {
        return (screenWidth - WIDTH) / 2 - (tooNarrow(screenWidth) ? 0 : 86);
    }

    public static int bookY(int screenHeight) {
        return (screenHeight - HEIGHT) / 2;
    }

    /** builds the search box (call from the screen's initGui while the book is open) */
    public void init(FontRenderer font, int screenWidth, int screenHeight) {
        int xo = bookX(screenWidth);
        int yo = bookY(screenHeight);
        this.search = new GuiTextField(900, font, xo + 25, yo + 14, 80, font.FONT_HEIGHT + 5);
        this.search.setMaxStringLength(50);
        this.search.setEnableBackgroundDrawing(false);
        this.search.setTextColor(0xFFFFFF);
        this.search.setText(this.lastSearch);
    }

    /** a recipe in the book: its place in the table's recipe list (what the server is sent) and the recipe */
    private static final class Entry {
        final int index;
        final StationRecipe recipe;

        Entry(int index, StationRecipe recipe) {
            this.index = index;
            this.recipe = recipe;
        }
    }

    /** the table's recipes you've unlocked */
    private List<Entry> entries(EntityPlayerSP player) {
        List<Entry> out = new ArrayList<>();
        String q = this.lastSearch.trim().toLowerCase(Locale.ROOT);
        List<StationRecipe> all = StationRecipe.all(this.station);
        for (int i = 0; i < all.size(); i++) {
            Entry e = new Entry(i, all.get(i));
            if (!player.getRecipeBook().isUnlocked(e.recipe)) continue;
            if (this.filtering() && !canMake(player.inventory, e)) continue;
            if (!q.isEmpty() && !e.recipe.result().getDisplayName().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(e);
        }
        return out;
    }

    private static int have(InventoryPlayer inv, ItemStack wanted) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (!s.isEmpty() && ItemStack.areItemsEqual(s, wanted) && ItemStack.areItemStackTagsEqual(s, wanted)) n += s.getCount();
        }
        return n;
    }

    private static boolean canMake(InventoryPlayer inv, Entry e) {
        for (ItemStack t : e.recipe.ingredients()) if (have(inv, t) < t.getCount()) return false;
        return true;
    }

    private int pages(int count) {
        return Math.max(1, (count + COLS * ROWS - 1) / (COLS * ROWS));
    }

    /** the area the book covers, including its tab */
    public boolean contains(double mx, double my, int screenWidth, int screenHeight) {
        int xo = bookX(screenWidth);
        int yo = bookY(screenHeight);
        return GuiUtil.in(mx, my, xo, yo, WIDTH, HEIGHT) || GuiUtil.in(mx, my, xo - 32, yo + 3, 35, 27);
    }

    public void render(GuiScreen screen, FontRenderer font, int screenWidth, int screenHeight, int mouseX, int mouseY) {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return;
        int xo = bookX(screenWidth);
        int yo = bookY(screenHeight);
        // the one tab (selected), with the table as its icon
        GuiUtil.blit(TEXTURE, xo - 30 - 2, yo + 3, 188, 2, 35, 27, 256, 256);
        GuiUtil.blit(TEXTURE, xo, yo, 1, 1, WIDTH, HEIGHT, 256, 256);
        GuiUtil.item(new ItemStack(this.station.block.get()), xo - 30 + 9 - 2, yo + 3 + 5);
        // search box
        if (this.search != null) {
            if (!this.search.isFocused() && this.search.getText().isEmpty()) {
                font.drawString(TextFormatting.ITALIC + I18n.format("gui.recipebook.search_hint"), xo + 25, yo + 14, 0xBFBFBF);
            } else {
                this.search.drawTextBox();
            }
        }
        // filter toggle
        boolean filterHover = GuiUtil.in(mouseX, mouseY, xo + 110, yo + 12, 26, 16);
        GuiUtil.blit(TEXTURE, xo + 110, yo + 12, this.filtering() ? 180 : 152, filterHover ? 59 : 41, 26, 16, 256, 256);

        List<Entry> list = this.entries(player);
        int pages = this.pages(list.size());
        this.page = Math.min(this.page, pages - 1);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < COLS * ROWS; i++) {
            int idx = this.page * COLS * ROWS + i;
            if (idx >= list.size()) break;
            Entry e = list.get(idx);
            int sx = xo + 11 + (i % COLS) * 25;
            int sy = yo + 31 + (i / COLS) * 25;
            GuiUtil.blit(TEXTURE, sx, sy, canMake(player.inventory, e) ? 29 : 54, 206, 25, 25, 256, 256);
            ItemStack res = e.recipe.result();
            GuiUtil.item(res, sx + 4, sy + 4);
            if (GuiUtil.in(mouseX, mouseY, sx, sy, 25, 25)) hovered = res;
        }
        if (pages > 1) {
            if (this.page > 0) {
                GuiUtil.blit(TEXTURE, xo + 38, yo + 137, 14, GuiUtil.in(mouseX, mouseY, xo + 38, yo + 137, 12, 17) ? 226 : 208, 12, 17, 256, 256);
            }
            if (this.page < pages - 1) {
                GuiUtil.blit(TEXTURE, xo + 93, yo + 137, 1, GuiUtil.in(mouseX, mouseY, xo + 93, yo + 137, 12, 17) ? 226 : 208, 12, 17, 256, 256);
            }
            String text = I18n.format("gui.recipebook.page", this.page + 1, pages);
            font.drawString(text, xo + 73 - font.getStringWidth(text) / 2, yo + 141, -1);
        }
        if (filterHover) {
            GuiUtil.tooltip(screen, I18n.format(this.filtering() ? "gui.recipebook.toggleRecipes.craftable" : "gui.recipebook.toggleRecipes.all"), mouseX, mouseY);
        } else if (!hovered.isEmpty()) {
            GuiUtil.tooltip(screen, screen.getItemToolTip(hovered), mouseX, mouseY);
        }
    }

    /** ghost ingredients in the table, drawn like vanilla's (call after the table background) */
    public void renderGhosts(int left, int top, List<Slot> grid) {
        for (Slot s : grid) {
            if (s.getHasStack()) {
                this.clearGhosts();
                return;
            }
        }
        for (Map.Entry<Slot, ItemStack> e : this.ghosts.entrySet()) GuiUtil.ghost(e.getValue(), left + e.getKey().xPos, top + e.getKey().yPos);
        if (this.ghostResultSlot != null && !this.ghostResult.isEmpty() && !this.ghostResultSlot.getHasStack()) {
            GuiUtil.ghost(this.ghostResult, left + this.ghostResultSlot.xPos, top + this.ghostResultSlot.yPos);
        }
    }

    private void clearGhosts() {
        this.ghosts.clear();
        this.ghostResultSlot = null;
        this.ghostResult = ItemStack.EMPTY;
    }

    /** @return true if the click was on the book */
    public boolean click(int mx, int my, int button, int screenWidth, int screenHeight, EduMenu menu, List<Slot> grid, Slot resultSlot) {
        if (!this.contains(mx, my, screenWidth, screenHeight)) return false;
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) return true;
        int xo = bookX(screenWidth);
        int yo = bookY(screenHeight);
        if (this.search != null) this.search.mouseClicked(mx, my, button);
        if (GuiUtil.in(mx, my, xo + 110, yo + 12, 26, 16)) {
            FILTERING.put(this.station.name, !this.filtering());
            this.page = 0;
            return true;
        }
        List<Entry> list = this.entries(player);
        int pages = this.pages(list.size());
        if (this.page > 0 && GuiUtil.in(mx, my, xo + 38, yo + 137, 12, 17)) {
            this.page--;
            return true;
        }
        if (this.page < pages - 1 && GuiUtil.in(mx, my, xo + 93, yo + 137, 12, 17)) {
            this.page++;
            return true;
        }
        for (int i = 0; i < COLS * ROWS; i++) {
            int idx = this.page * COLS * ROWS + i;
            if (idx >= list.size()) break;
            if (!GuiUtil.in(mx, my, xo + 11 + (i % COLS) * 25, yo + 31 + (i / COLS) * 25, 25, 25)) continue;
            Entry e = list.get(idx);
            // the server takes out what's in the table, then fills it with whatever you have of the recipe
            menu.pressButton(StationPlacement.PLACE_BASE + e.index);
            this.clearGhosts();
            if (!canMake(player.inventory, e)) {
                // vanilla shows what's missing as ghost items in the grid
                List<ItemStack> ings = e.recipe.ingredients();
                for (int k = 0; k < ings.size() && k < grid.size(); k++) this.ghosts.put(grid.get(k), ings.get(k).copy());
                this.ghostResultSlot = resultSlot;
                this.ghostResult = e.recipe.result().copy();
            }
            return true;
        }
        return true;
    }

    /** @return true if the key went to the search box */
    public boolean keyTyped(char c, int key) {
        if (this.search == null || !this.search.isFocused() || key == 1) return false;
        this.search.textboxKeyTyped(c, key);
        if (!this.search.getText().equals(this.lastSearch)) {
            this.lastSearch = this.search.getText();
            this.page = 0;
        }
        return true;
    }

    public void tick() {
        if (this.search != null) this.search.updateCursorCounter();
    }
}
