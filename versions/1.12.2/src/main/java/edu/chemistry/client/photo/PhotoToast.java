package edu.chemistry.client.photo;

import edu.chemistry.client.gui.GuiUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * What you see when a picture is taken: Bedrock's screenshot flash (the screen goes white and fades out, easing
 * in_expo) and a small copy of the picture, framed like the portfolio's photos, in the corner for two seconds.
 */
public final class PhotoToast {
    private static final long FLASH_MS = 500L;
    private static final long SHOW_MS = 2000L;
    private static final long FADE_MS = 400L;
    private static long flashStart = -1L;
    private static long shownAt = -1L;
    private static ResourceLocation picture;

    public static void flash() {
        flashStart = Minecraft.getSystemTime();
    }

    public static void show(ResourceLocation tex) {
        if (tex == null) return;
        picture = tex;
        shownAt = Minecraft.getSystemTime();
    }

    private static int alpha(float a) {
        return Math.max(0, Math.min(255, Math.round(a * 255.0F)));
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        ScaledResolution res = event.getResolution();
        render(res.getScaledWidth(), res.getScaledHeight());
    }

    private static void corner(ResourceLocation tex, int x, int y, int c, float a) {
        GuiUtil.bind(tex);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, a);
        Gui.drawScaledCustomSizeModalRect(x, y, 0, 0, 19, 19, c, c, 19, 19);
    }

    public static void render(int screenW, int screenH) {
        long now = Minecraft.getSystemTime();
        if (picture != null && shownAt >= 0L) {
            long t = now - shownAt;
            if (t > SHOW_MS) {
                picture = null;
            } else {
                float a = t > SHOW_MS - FADE_MS ? (SHOW_MS - t) / (float) FADE_MS : 1.0F;
                int[] size = PortfolioStore.size(picture);
                int w = Math.max(80, screenW / 5);
                int h = Math.round(w * size[1] / (float) size[0]);
                int x = screenW - w - 10;
                int y = 10;
                int border = 3;
                int alphaByte = alpha(a) << 24;
                // a parchment border like the portfolio's pages, then the picture with the portfolio's photo corners
                GuiUtil.fill(x - border - 1, y - border - 1, x + w + border + 1, y + h + border + 1, alphaByte | 0x4C3A2A);
                GuiUtil.fill(x - border, y - border, x + w + border, y + h + border, alphaByte | 0xF1E7D0);
                GuiUtil.bind(picture);
                GlStateManager.enableBlend();
                GlStateManager.color(1.0F, 1.0F, 1.0F, a);
                Gui.drawScaledCustomSizeModalRect(x, y, 0, 0, size[0], size[1], w, h, size[0], size[1]);
                int c = 8;
                corner(PortfolioScreen.ui("photo_corner_tl"), x - 1, y - 1, c, a);
                corner(PortfolioScreen.ui("photo_corner_tr"), x + w - c + 1, y - 1, c, a);
                corner(PortfolioScreen.ui("photo_corner_bl"), x - 1, y + h - c + 1, c, a);
                corner(PortfolioScreen.ui("photo_corner_br"), x + w - c + 1, y + h - c + 1, c, a);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
        if (flashStart >= 0L) {
            long t = now - flashStart;
            if (t > FLASH_MS) {
                flashStart = -1L;
            } else {
                float p = t / (float) FLASH_MS;
                float eased = p == 0.0F ? 0.0F : (float) Math.pow(2.0, 10.0 * p - 10.0);
                GuiUtil.fill(0, 0, screenW, screenH, (alpha(1.0F - eased) << 24) | 0xFFFFFF);
            }
        }
    }
}
