package edu.chemistry.client.gui;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Small drawing helpers for the mod's screens. */
public final class GuiUtil {
    private GuiUtil() {
    }

    public static void bind(ResourceLocation texture) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    }

    /** draws part of a texture of any size */
    public static void blit(ResourceLocation texture, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        bind(texture);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, texW, texH);
    }

    /** draws part of a texture, stretched to w2 x h2 */
    public static void blitScaled(ResourceLocation texture, int x, int y, float u, float v, int w, int h, int w2, int h2, int texW, int texH) {
        bind(texture);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, w, h, w2, h2, texW, texH);
    }

    public static void fill(int x0, int y0, int x1, int y1, int argb) {
        Gui.drawRect(x0, y0, x1, y1, argb);
    }

    public static void item(ItemStack stack, int x, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, stack, x, y, null);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    /** a recipe book ghost: the item faded, over a red tint (like vanilla's) */
    public static void ghost(ItemStack stack, int x, int y) {
        Gui.drawRect(x, y, x + 16, y + 16, 0x30FF0000);
        item(stack, x, y);
        GlStateManager.depthFunc(516);
        Gui.drawRect(x, y, x + 16, y + 16, 0x30FFFFFF);
        GlStateManager.depthFunc(515);
    }

    public static void tooltip(GuiScreen screen, List<String> lines, int x, int y) {
        if (lines.isEmpty()) return;
        screen.drawHoveringText(lines, x, y);
        GlStateManager.disableLighting();
    }

    public static void tooltip(GuiScreen screen, String line, int x, int y) {
        tooltip(screen, Collections.singletonList(line), x, y);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static FontRenderer font() {
        return Minecraft.getMinecraft().fontRenderer;
    }
}
