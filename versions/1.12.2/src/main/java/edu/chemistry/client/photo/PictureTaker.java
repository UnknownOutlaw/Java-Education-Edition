package edu.chemistry.client.photo;

import edu.chemistry.EduMod;
import edu.chemistry.client.code.CodeBuilderClient;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ScreenShotHelper;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Takes a camera picture. Your own camera's picture is grabbed as soon as the world is drawn, before the HUD, your hand
 * and any screen go on top. A tripod camera's picture is drawn from its lens once the frame is done, into the game's
 * picture buffer, then the frame you see is put back, so your view never jumps to the camera. Sneaking with the camera
 * takes a close-up (the middle of the view).
 */
public final class PictureTaker {
    /** pictures are square like a map, and at most this many pixels across (a multiple of the map's 128) */
    private static final int MAX_SIZE = 1024;
    private static final int MAP_PIXELS = 128;
    private static boolean pending;
    private static boolean closeUp;
    private static Entity camera;
    /** drawing the tripod's own view right now (so the world-drawn event doesn't take another picture) */
    private static boolean drawingLens;
    private static Framebuffer saved;

    public static void request(boolean closeUpShot, Entity from) {
        if (pending) return;
        closeUp = closeUpShot;
        camera = from;
        pending = true;
    }

    public static boolean drawingLens() {
        return drawingLens;
    }

    /** your own camera: the world has just been drawn (no HUD or hand yet) */
    @SubscribeEvent
    public void worldDrawn(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!pending || drawingLens || camera != mc.player && camera != null) return;
        pending = false;
        capture(mc.getFramebuffer());
    }

    /** a tripod camera: the frame is done; draw the lens's view, take it, and put the frame back */
    @SubscribeEvent
    public void frameDone(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pending) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || camera == null || camera == mc.player) return;
        pending = false;
        if (camera.isDead) {
            camera = null;
            return;
        }
        Framebuffer main = mc.getFramebuffer();
        int w = main.framebufferWidth;
        int h = main.framebufferHeight;
        if (saved == null || saved.framebufferWidth != w || saved.framebufferHeight != h) {
            if (saved != null) saved.deleteFramebuffer();
            saved = new Framebuffer(w, h, false);
        }
        // keep the frame you see
        saved.bindFramebuffer(true);
        main.framebufferRenderExt(w, h, true);
        main.bindFramebuffer(true);
        Entity view = mc.getRenderViewEntity();
        boolean hideGui = mc.gameSettings.hideGUI;
        int perspective = mc.gameSettings.thirdPersonView;
        try {
            drawingLens = true;
            mc.gameSettings.hideGUI = true;
            mc.gameSettings.thirdPersonView = 0;
            mc.setRenderViewEntity(camera);
            mc.entityRenderer.renderWorld(event.renderTickTime, System.nanoTime() + 1_000_000_000L / 60);
            main.bindFramebuffer(true);
            capture(main);
        } catch (RuntimeException e) {
            EduMod.LOG.warn("Couldn't take the tripod camera's picture", e);
        } finally {
            drawingLens = false;
            mc.setRenderViewEntity(view != null ? view : mc.player);
            mc.gameSettings.hideGUI = hideGui;
            mc.gameSettings.thirdPersonView = perspective;
            camera = null;
            // the frame you see goes back
            main.bindFramebuffer(true);
            GlStateManager.matrixMode(5889);
            GlStateManager.loadIdentity();
            GlStateManager.matrixMode(5888);
            GlStateManager.loadIdentity();
            saved.framebufferRenderExt(w, h, true);
            main.bindFramebuffer(true);
        }
    }

    private static void capture(Framebuffer fb) {
        try {
            BufferedImage frame = ScreenShotHelper.createScreenshot(fb.framebufferWidth, fb.framebufferHeight, fb);
            save(frame, closeUp);
        } catch (RuntimeException e) {
            EduMod.LOG.warn("Couldn't take the picture", e);
        }
        PhotoToast.flash();
    }

    private static void save(BufferedImage frame, boolean zoom) {
        // the biggest square in the middle of the view (half as wide for a close-up), so the picture fills a map
        int side = Math.min(frame.getWidth(), frame.getHeight());
        if (zoom) side /= 2;
        int sx = (frame.getWidth() - side) / 2;
        int sy = (frame.getHeight() - side) / 2;
        int size = pictureSize(side);
        BufferedImage out = PhotoCodec.resize(frame, sx, sy, side, side, size, size);
        PortfolioStore store = PortfolioStore.current();
        PortfolioStore.Photo p = store.add(out, "");
        if (p != null) PhotoToast.show(store.texture(p));
        CodeBuilderClient.localEvent("CameraUsed");
    }

    /** the picture's size: never bigger than the view, at most {@link #MAX_SIZE}, and a whole number of map pixels */
    static int pictureSize(int side) {
        int size = Math.min(side, MAX_SIZE);
        return size >= MAP_PIXELS ? size - size % MAP_PIXELS : Math.max(1, size);
    }
}
