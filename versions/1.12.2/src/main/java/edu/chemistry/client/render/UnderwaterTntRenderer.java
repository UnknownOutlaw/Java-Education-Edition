package edu.chemistry.client.render;

import edu.chemistry.entity.UnderwaterPrimedTnt;
import edu.chemistry.registry.EduBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/** Primed underwater TNT: vanilla's swelling, flashing TNT, drawn as the underwater TNT block. */
public class UnderwaterTntRenderer extends Render<UnderwaterPrimedTnt> {
    public UnderwaterTntRenderer(RenderManager manager) {
        super(manager);
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(UnderwaterPrimedTnt entity, double x, double y, double z, float yaw, float partialTicks) {
        BlockRendererDispatcher blocks = Minecraft.getMinecraft().getBlockRendererDispatcher();
        IBlockState state = EduBlocks.UNDERWATER_TNT.getDefaultState();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.5F, (float) z);
        float left = entity.getFuse() - partialTicks + 1.0F;
        if (left < 10.0F) {
            float f = MathHelper.clamp(1.0F - left / 10.0F, 0.0F, 1.0F);
            f *= f;
            f *= f;
            float s = 1.0F + f * 0.3F;
            GlStateManager.scale(s, s, s);
        }
        float flash = (1.0F - left / 100.0F) * 0.8F;
        this.bindEntityTexture(entity);
        GlStateManager.rotate(-90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(-0.5F, -0.5F, 0.5F);
        blocks.renderBlockBrightness(state, entity.getBrightness());
        if (entity.getFuse() / 5 % 2 == 0) {
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.DST_ALPHA);
            GlStateManager.color(1.0F, 1.0F, 1.0F, flash);
            GlStateManager.doPolygonOffset(-3.0F, -3.0F);
            GlStateManager.enablePolygonOffset();
            blocks.renderBlockBrightness(state, 1.0F);
            GlStateManager.doPolygonOffset(0.0F, 0.0F);
            GlStateManager.disablePolygonOffset();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
        }
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(UnderwaterPrimedTnt entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
