package edu.chemistry.client.photo;

import edu.chemistry.EduRules;
import edu.chemistry.item.PhotoItem;
import edu.chemistry.photo.Photos;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/**
 * Photos shown the way maps are: held in first person and in item frames, where the picture covers the frame's face.
 * The picture sits on the map's paper, as large as it fits with its own shape. Sizes are in map units (128 = a map).
 */
public final class PhotoRender {
    public static final class Picture {
        final ResourceLocation texture;
        final int width;
        final int height;

        Picture(ResourceLocation texture, int width, int height) {
            this.texture = texture;
            this.width = width;
            this.height = height;
        }
    }

    private static final ResourceLocation PAPER = new ResourceLocation("textures/map/map_background.png");
    private static final float PAPER_BORDER = 7.0F / 142.0F;
    /** pictures by the item's NBT (a photo's NBT is replaced, not changed, when it changes) */
    private static final Map<NBTTagCompound, Picture> CACHE = new WeakHashMap<>();

    private PhotoRender() {
    }

    /** the picture to show for this stack, or null when it isn't a photo with a picture (or Education Edition is off) */
    public static Picture of(ItemStack stack) {
        if (!EduRules.clientEnabled || !(stack.getItem() instanceof PhotoItem) || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        if (CACHE.containsKey(tag)) return CACHE.get(tag);
        Picture picture = load(stack);
        CACHE.put(tag, picture);
        return picture;
    }

    private static Picture load(ItemStack stack) {
        byte[] image = Photos.image(stack);
        if (image == null) return null;
        String id = Photos.id(stack);
        String key = "item/" + (id.trim().isEmpty() ? Integer.toHexString(java.util.Arrays.hashCode(image)) : id);
        ResourceLocation texture = PortfolioStore.register(key, image);
        if (texture == null) return null;
        int[] size = PortfolioStore.size(texture);
        return new Picture(texture, size[0], size[1]);
    }

    /** held in first person, like a map in one hand */
    public static void inHand(EnumHand hand, float swing, float equip, Picture picture) {
        Minecraft mc = Minecraft.getMinecraft();
        EnumHandSide side = hand == EnumHand.MAIN_HAND ? mc.player.getPrimaryHand() : mc.player.getPrimaryHand().opposite();
        float s = side == EnumHandSide.RIGHT ? 1.0F : -1.0F;
        GlStateManager.pushMatrix();
        GlStateManager.translate(s * 0.125F, -0.125F, 0.0F);
        GlStateManager.translate(s * 0.51F, -0.08F + equip * -1.2F, -0.75F);
        float root = MathHelper.sqrt(swing);
        float sin = MathHelper.sin(root * (float) Math.PI);
        GlStateManager.translate(s * -0.5F * sin, 0.4F * MathHelper.sin(root * ((float) Math.PI * 2F)) - 0.3F * sin,
            -0.3F * MathHelper.sin(swing * (float) Math.PI));
        GlStateManager.rotate(sin * -45.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(s * sin * -30.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.scale(0.38F, 0.38F, 0.38F);
        GlStateManager.disableLighting();
        GlStateManager.translate(-0.5F, -0.5F, 0.0F);
        GlStateManager.scale(1.0F / 128.0F, 1.0F / 128.0F, 1.0F / 128.0F);
        quad(PAPER, -7.0F, -7.0F, 142.0F, 142.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F);
        picture(picture, -0.01F);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    /** in an item frame: turned like a map (quarter turns only) and covering the frame's whole face */
    public static void inFrame(Picture picture, int rotation) {
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(rotation % 4 * 90.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.scale(0.0078125F, 0.0078125F, 0.0078125F);
        GlStateManager.translate(-64.0F, -64.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, -1.0F);
        quad(PAPER, 0.0F, 0.0F, 128.0F, 128.0F, PAPER_BORDER, PAPER_BORDER, 1.0F - PAPER_BORDER, 1.0F - PAPER_BORDER, -0.01F);
        picture(picture, -0.02F);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void picture(Picture picture, float z) {
        float scale = Math.min(128.0F / picture.width, 128.0F / picture.height);
        float w = picture.width * scale;
        float h = picture.height * scale;
        quad(picture.texture, (128.0F - w) / 2.0F, (128.0F - h) / 2.0F, w, h, 0.0F, 0.0F, 1.0F, 1.0F, z);
    }

    private static void quad(ResourceLocation texture, float x, float y, float w, float h, float u0, float v0, float u1, float v1, float z) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder b = tess.getBuffer();
        b.begin(7, DefaultVertexFormats.POSITION_TEX);
        b.pos(x, y + h, z).tex(u0, v1).endVertex();
        b.pos(x + w, y + h, z).tex(u1, v1).endVertex();
        b.pos(x + w, y, z).tex(u1, v0).endVertex();
        b.pos(x, y, z).tex(u0, v0).endVertex();
        tess.draw();
    }
}
