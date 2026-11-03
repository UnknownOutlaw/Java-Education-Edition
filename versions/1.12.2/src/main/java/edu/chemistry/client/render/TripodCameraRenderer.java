package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.entity.TripodCameraEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** The tripod camera: a camera box on four splayed legs (18 degrees, like Education's), with Education's texture. */
public class TripodCameraRenderer extends Render<TripodCameraEntity> {
    private static final ResourceLocation TEXTURE = EduMod.id("textures/entity/camera_tripod.png");
    private final ModelBase model = Part.model(64, 32);
    private final Part body;
    private final Part[] legs = new Part[4];

    public TripodCameraRenderer(RenderManager manager) {
        super(manager);
        this.body = new Part(this.model).box(0, 0, -4.0F, -4.0F, -5.0F, 8, 8, 10).pose(0.0F, -1.0F, 0.0F);
        float splay = (float) Math.toRadians(18.0);
        float[][] rot = {{splay, 0, 0}, {-splay, 0, 0}, {0, 0, splay}, {0, 0, -splay}};
        for (int i = 0; i < 4; i++) {
            this.legs[i] = new Part(this.model).box(36, 0, -0.5F, 1.0F, -0.5F, 1, 22, 1).pose(0.0F, 2.0F, 0.0F, rot[i][0], rot[i][1], rot[i][2]);
        }
        this.shadowSize = 0.4F;
    }

    /** not while you're looking through it (taking a picture from the tripod) */
    @Override
    public boolean shouldRender(TripodCameraEntity camera, ICamera frustum, double x, double y, double z) {
        if (Minecraft.getMinecraft().getRenderViewEntity() == camera) return false;
        return super.shouldRender(camera, frustum, x, y, z);
    }

    @Override
    protected ResourceLocation getEntityTexture(TripodCameraEntity camera) {
        return TEXTURE;
    }

    private void drawModel(float pitch) {
        this.body.rotateAngleX = (float) Math.toRadians(pitch);
        this.body.render(0.0625F);
        for (Part leg : this.legs) leg.render(0.0625F);
        this.body.reset();
    }

    @Override
    public void doRender(TripodCameraEntity camera, double x, double y, double z, float entityYaw, float partialTicks) {
        float yaw = camera.prevRotationYaw + net.minecraft.util.math.MathHelper.wrapDegrees(camera.rotationYaw - camera.prevRotationYaw) * partialTicks;
        float pitch = camera.prevRotationPitch + (camera.rotationPitch - camera.prevRotationPitch) * partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        GlStateManager.translate(0.0F, -1.501F, 0.0F);
        this.bindEntityTexture(camera);
        this.drawModel(pitch);
        // flashes white like lit TNT while counting down
        int timer = camera.getTimer();
        if (timer > 0 && timer / 5 % 2 == 0) {
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.DST_ALPHA);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 0.5F);
            GlStateManager.doPolygonOffset(-3.0F, -3.0F);
            GlStateManager.enablePolygonOffset();
            this.drawModel(pitch);
            GlStateManager.doPolygonOffset(0.0F, 0.0F);
            GlStateManager.disablePolygonOffset();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
        }
        GlStateManager.popMatrix();
        super.doRender(camera, x, y, z, entityYaw, partialTicks);
    }
}
