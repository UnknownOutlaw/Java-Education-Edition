package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.block.ChalkboardTile;
import edu.chemistry.client.gui.TextWrap;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

/**
 * Draws a chalkboard from its bottom-left cell: a thin slate panel in a wooden frame (flat against the wall, or standing
 * on wooden legs) with the text written on it in chalk.
 */
public class ChalkboardRenderer extends TileEntitySpecialRenderer<ChalkboardTile> {
    private static final int CHALK = 0xFFFFFF;
    private static final int LINE_HEIGHT = 10;

    public static List<String> wrap(FontRenderer font, String text, ChalkboardBlock.Size size) {
        List<String> out = TextWrap.strings(font, text, size.textWidth);
        return out.size() > size.lines ? out.subList(0, size.lines) : out;
    }

    public static ResourceLocation texture(ChalkboardBlock.Size size, boolean wall) {
        return EduMod.id("textures/entity/chalkboard/" + size.name + (wall ? "_wall" : "_standing") + ".png");
    }

    @Override
    public boolean isGlobalRenderer(ChalkboardTile te) {
        return true;
    }

    @Override
    public void render(ChalkboardTile be, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (be.getPart() != 0 || be.getWorld() == null) return;
        IBlockState block = be.getWorld().getBlockState(be.getPos());
        if (!(block.getBlock() instanceof ChalkboardBlock)) return;
        ChalkboardBlock.Size size = be.size();
        boolean wall = block.getValue(ChalkboardBlock.WALL);
        float angle = !wall && size == ChalkboardBlock.Size.SLATE ? be.getRotation() * 22.5F
            : block.getValue(ChalkboardBlock.FACING).getHorizontalAngle();
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        List<String> lines = wrap(font, be.getText(), size);
        int w = size.width * 16;
        // 4px short of the full height: wall ones stop 4px above the bottom, standing ones stand on 4px legs
        int h = size.height * 16 - 4;
        float bottom = 4;
        float z0 = wall ? 0 : 7.5F;
        float z1 = z0 + 1;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.translate(0.5F, 0.0F, 0.5F);
        GlStateManager.rotate(-angle, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(-0.5F, 0.0F, -0.5F);
        GlStateManager.disableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int light = be.getWorld().getCombinedLight(be.getPos(), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536.0F);

        this.bindTexture(texture(size, wall));
        int texW = w;
        int texH = 2 * h + 4;
        float[] front = {0, 0, w, h};
        float[] back = {0, h, w, 2 * h};
        float[] wood = {0, 2 * h, 4, 2 * h + 4};
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        buf.begin(7, DefaultVertexFormats.POSITION_TEX);
        box(buf, texW, texH, 0, bottom, z0, w, bottom + h, z1, front, back, wood);
        if (!wall) {
            if (size == ChalkboardBlock.Size.SLATE) {
                box(buf, texW, texH, 7, 0, 7, 9, 4, 9, wood, wood, wood);
            } else {
                box(buf, texW, texH, 2, 0, 7, 4, 4, 9, wood, wood, wood);
                box(buf, texW, texH, w - 4, 0, 7, w - 2, 4, 9, wood, wood, wood);
            }
        }
        tess.draw();

        // chalk writing, in the slate area inside the 1px wooden frame, at full brightness like Education's
        float innerW = w - 2;
        float innerH = h - 2;
        float scale = innerW / size.textWidth;
        if (size.lines * LINE_HEIGHT * scale > innerH) scale = innerH / (size.lines * LINE_HEIGHT);
        float top = bottom + h - 1.0F;
        GlStateManager.translate(1.0F / 16.0F, top / 16.0F, (z1 + 0.05F) / 16.0F);
        GlStateManager.scale(scale / 16.0F, -scale / 16.0F, scale / 16.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GlStateManager.depthMask(false);
        for (int i = 0; i < lines.size(); i++) font.drawString(lines.get(i), 0, i * LINE_HEIGHT, CHALK);
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** a box in pixel units (1/16 of a block) with UVs in texture pixels */
    private static void box(BufferBuilder b, int texW, int texH, float x0, float y0, float z0, float x1, float y1, float z1,
                            float[] front, float[] back, float[] side) {
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        quad(b, texW, texH, front, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(b, texW, texH, back, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(b, texW, texH, side, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(b, texW, texH, side, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(b, texW, texH, side, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(b, texW, texH, side, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private static void quad(BufferBuilder b, int texW, int texH, float[] uv, float... p) {
        float u0 = uv[0] / texW;
        float v0 = uv[1] / texH;
        float u1 = uv[2] / texW;
        float v1 = uv[3] / texH;
        float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        for (int i = 0; i < 4; i++) b.pos(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).tex(uvs[i][0], uvs[i][1]).endVertex();
    }
}
