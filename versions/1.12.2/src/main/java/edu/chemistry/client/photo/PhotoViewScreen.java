package edu.chemistry.client.photo;

import edu.chemistry.photo.Photos;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Looking at a photo item: the picture on a page with its caption under it. */
public class PhotoViewScreen extends GuiScreen {
    private static final int W = 240;
    private static final int H = 200;
    private final ItemStack stack;

    public PhotoViewScreen(ItemStack stack) {
        this.stack = stack.copy();
    }

    @Override
    public void initGui() {
        int x = (this.width - W) / 2;
        int y = (this.height - H) / 2;
        this.buttonList.clear();
        this.buttonList.add(new PortfolioScreen.IconButton(0, x + W - 16, y + 2, 14, 14, "close_button_default", "close_button_hover", 15, 15,
            I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        this.mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        this.drawDefaultBackground();
        int x = (this.width - W) / 2;
        int y = (this.height - H) / 2;
        PortfolioScreen.frame(x, y, W, H);
        byte[] image = Photos.image(this.stack);
        ResourceLocation tex = image == null ? null : PortfolioStore.register("item/" + Photos.id(this.stack), image);
        if (tex != null) PortfolioScreen.picture(tex, x + 20, y + 20, W - 40, H - 70, true);
        List<String> lines = this.fontRenderer.listFormattedStringToWidth(Photos.caption(this.stack), W - 40);
        for (int i = 0; i < lines.size() && i < 4; i++) {
            String s = lines.get(i);
            this.fontRenderer.drawString(s, x + W / 2 - this.fontRenderer.getStringWidth(s) / 2, y + H - 46 + i * 10, 0xBBA286);
        }
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
