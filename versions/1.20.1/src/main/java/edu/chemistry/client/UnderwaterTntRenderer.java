package edu.chemistry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import edu.chemistry.entity.UnderwaterPrimedTnt;
import edu.chemistry.registry.EduBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Lit underwater TNT. Minecraft 1.20.1's TNT renderer always draws plain TNT, so this draws the underwater block instead. */
public class UnderwaterTntRenderer extends EntityRenderer<UnderwaterPrimedTnt> {
    private final BlockRenderDispatcher blockRenderer;

    public UnderwaterTntRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(UnderwaterPrimedTnt tnt, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.5F, 0.0F);
        int fuse = tnt.getFuse();
        if (fuse - partialTick + 1.0F < 10.0F) {
            float h = Mth.clamp(1.0F - (fuse - partialTick + 1.0F) / 10.0F, 0.0F, 1.0F);
            h *= h;
            h *= h;
            float scale = 1.0F + h * 0.3F;
            poseStack.scale(scale, scale, scale);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.translate(-0.5F, -0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        TntMinecartRenderer.renderWhiteSolidBlock(this.blockRenderer, EduBlocks.UNDERWATER_TNT.defaultBlockState(), poseStack, buffers, light, fuse / 5 % 2 == 0);
        poseStack.popPose();
        super.render(tnt, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(UnderwaterPrimedTnt tnt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
