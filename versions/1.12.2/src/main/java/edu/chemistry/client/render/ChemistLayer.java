package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.registry.EduVillagers;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;

/**
 * The Chemist's clothes: Chemists use the plain villager (or zombie villager) skin, and this draws the Chemist's goggles and
 * coat over it, the way newer Minecraft draws every profession.
 */
public class ChemistLayer<T extends EntityLivingBase> implements LayerRenderer<T> {
    private static final ResourceLocation VILLAGER = EduMod.id("textures/entity/villager/profession/chemist.png");
    private static final ResourceLocation ZOMBIE = EduMod.id("textures/entity/zombie_villager/profession/chemist.png");

    private final RenderLivingBase<T> renderer;
    private final boolean zombie;

    public ChemistLayer(RenderLivingBase<T> renderer, boolean zombie) {
        this.renderer = renderer;
        this.zombie = zombie;
    }

    private static boolean isChemist(EntityLivingBase entity) {
        if (EduVillagers.CHEMIST == null) return false;
        if (entity instanceof EntityVillager) return ((EntityVillager) entity).getProfessionForge() == EduVillagers.CHEMIST;
        if (entity instanceof EntityZombieVillager) return ((EntityZombieVillager) entity).getForgeProfession() == EduVillagers.CHEMIST;
        return false;
    }

    @Override
    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                              float headPitch, float scale) {
        if (entity.isInvisible() || !isChemist(entity)) return;
        this.renderer.bindTexture(this.zombie ? ZOMBIE : VILLAGER);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.depthFunc(515);
        this.renderer.getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.disableBlend();
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}
