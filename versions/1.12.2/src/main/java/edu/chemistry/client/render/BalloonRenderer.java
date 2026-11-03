package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.entity.BalloonEntity;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/**
 * Bedrock's balloon (balloon.geo.json) on its own 22x22 greyscale texture, tinted with the balloon's dye colour, plus
 * the lead string down to whatever it is tied to.
 */
public class BalloonRenderer extends Render<BalloonEntity> {
    private static final ResourceLocation TEXTURE = EduMod.id("textures/entity/balloon.png");
    private static final double DANGLE_LENGTH = 0.6;
    /** same height as vanilla's lead knot on a fence */
    private static final double KNOT_Y = 0.375;
    private final ModelBase model = Part.model(22, 22);
    private final Part body;
    private final Part head;
    private final Part caps;

    public BalloonRenderer(RenderManager manager) {
        super(manager);
        // front and back panels, 6x7x1
        this.body = new Part(this.model).box(0, 7, -3.0008F, -8.9992F, -4.0F, 6, 7, 1).box(0, 7, -3.0F, -9.0F, 3.0008F, 6, 7, 1).pose(0, 0, 0);
        // the same two panels turned 90 degrees to make the left and right sides
        this.head = new Part(this.model).box(0, 7, -2.99996F, -4.0F, -4.00004F, 6, 7, 1).box(0, 7, -3.0F, -4.0008F, 2.9992F, 6, 7, 1)
            .pose(0.0F, -5.0F, 0.0F, 0.0F, (float) (-Math.PI / 2), 0.0F);
        // bottom cap, top cap and the 2x2 knot, turned to lie flat
        this.caps = new Part(this.model).box(0, 15, -3.0F, -3.0F, -4.0F, 6, 6, 1).box(0, 0, -3.0F, -2.99919F, 4.0F, 6, 6, 1)
            .box(14, 0, -1.0008F, -0.99997F, -4.99922F, 2, 2, 1).pose(0.0F, -5.0F, 0.0F, (float) (Math.PI / 2), 0.0F, 0.0F);
        this.shadowSize = 0.2F;
        this.shadowOpaque = 0.4F;
    }

    @Override
    protected ResourceLocation getEntityTexture(BalloonEntity entity) {
        return TEXTURE;
    }

    /** covers the balloon and its whole string, so the string stays visible even when the balloon is off screen */
    @Override
    public boolean shouldRender(BalloonEntity entity, ICamera camera, double camX, double camY, double camZ) {
        AxisAlignedBB box = entity.getRenderBoundingBox().grow(0.5).expand(0.0, -DANGLE_LENGTH - 0.5, 0.0);
        Entity holder = entity.getAttachedEntity();
        if (holder != null) box = box.union(holder.getRenderBoundingBox());
        BlockPos knot = entity.getKnot();
        if (knot != null) box = box.union(new AxisAlignedBB(knot));
        return entity.isInRangeToRender3d(camX, camY, camZ) && camera.isBoundingBoxInFrustum(box);
    }

    @Override
    public void doRender(BalloonEntity entity, double x, double y, double z, float yaw, float partialTicks) {
        int color = entity.getColor().getColorValue();
        float t = (entity.ticksExisted + partialTicks) * entity.swayRate();
        float sway = (float) Math.sin(t * 0.1F + entity.swayPhase()) * 3.0F;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(sway, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(sway * 0.6F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        this.bindEntityTexture(entity);
        GlStateManager.color(((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        float s = 0.0625F;
        this.body.render(s);
        this.head.render(s);
        this.caps.render(s);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();

        // the string, always pulled tight by the balloon: to the mob it's tied to, to a fence or wall, or dangling
        double bx = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double by = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks;
        double bz = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
        double ex;
        double ey;
        double ez;
        Entity holder = entity.getAttachedEntity();
        BlockPos knot = entity.getKnot();
        if (holder != null) {
            ex = holder.lastTickPosX + (holder.posX - holder.lastTickPosX) * partialTicks;
            ey = holder.lastTickPosY + (holder.posY - holder.lastTickPosY) * partialTicks + holder.height * 0.7;
            ez = holder.lastTickPosZ + (holder.posZ - holder.lastTickPosZ) * partialTicks;
        } else if (knot != null) {
            ex = knot.getX() + 0.5;
            ey = knot.getY() + KNOT_Y + 0.2;
            ez = knot.getZ() + 0.5;
        } else {
            ex = bx + Math.sin(t * 0.1F + entity.swayPhase()) * 0.06 - entity.motionX * 1.5;
            ey = by - DANGLE_LENGTH;
            ez = bz + Math.cos(t * 0.13F + entity.swayPhase()) * 0.06 - entity.motionZ * 1.5;
        }
        drawString(x, y, z, ex - bx, ey - by, ez - bz);
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    /** a straight lead-coloured string, built like vanilla's lead: two crossed ribbons in alternating shades */
    private static void drawString(double x, double y, double z, double dx, double dy, double dz) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();
        double half = 0.0125;
        double horizontal = dx * dx + dz * dz;
        double sx;
        double sz;
        if (horizontal >= 0.0001) {
            double scale = half / Math.sqrt(horizontal);
            sx = dz * scale;
            sz = dx * scale;
            ribbon(tess, buf, x, y, z, dx, dy, dz, sx, sz, 0.025);
            ribbon(tess, buf, x, y, z, dx, dy, dz, sx, sz, 0.0);
        } else {
            ribbon(tess, buf, x, y, z, dx, dy, dz, half, 0.0, 0.025);
            ribbon(tess, buf, x, y, z, dx, dy, dz, 0.0, half, 0.025);
        }
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
    }

    private static void ribbon(Tessellator tess, BufferBuilder buf, double x, double y, double z, double dx, double dy, double dz,
                               double sx, double sz, double lift) {
        buf.begin(5, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 24; i++) {
            float shade = i % 2 == 0 ? 1.0F : 0.7F;
            float r = 0.5F * shade;
            float g = 0.4F * shade;
            float b = 0.3F * shade;
            double f = i / 24.0;
            double px = x + dx * f;
            double py = y + dy * f;
            double pz = z + dz * f;
            buf.pos(px - sx, py + lift, pz + sz).color(r, g, b, 1.0F).endVertex();
            buf.pos(px + sx, py + 0.025 - lift, pz - sz).color(r, g, b, 1.0F).endVertex();
        }
        tess.draw();
    }
}
