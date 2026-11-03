package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.entity.NpcEntity;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/** Education's NPC (npc.geo.json: a villager-like body with folded arms) wearing one of the NPC skins; it watches nearby players. */
public class NpcRenderer extends Render<NpcEntity> {
    private final ModelBase model = Part.model(64, 64);
    private final Part body;
    private final Part head;
    private final Part leg0;
    private final Part leg1;

    public NpcRenderer(RenderManager manager) {
        super(manager);
        this.body = new Part(this.model).box(16, 20, -4.0F, 0.0F, -3.0F, 8, 12, 6).box(0, 38, -4.0F, 0.0F, -3.0F, 8, 18, 6, 0.5F).pose(0, 0, 0);
        this.head = new Part(this.model).box(0, 0, -4.0F, -10.0F, -4.0F, 8, 10, 8).pose(0, 0, 0);
        this.head.child(new Part(this.model).box(32, 0, -4.0F, -8.0F, -4.0F, 8, 8, 8, 0.5F).pose(0, 0, 0));
        this.head.child(new Part(this.model).box(24, 0, -1.0F, -1.0F, -6.0F, 2, 4, 2).pose(0.0F, -2.0F, 0.0F));
        this.body.child(this.head);
        // the arms are folded like a villager's
        this.body.child(new Part(this.model).box(40, 38, -4.0F, 2.0F, -2.0F, 8, 4, 4).box(44, 22, -8.0F, -2.0F, -2.0F, 4, 8, 4)
            .box(44, 46, 4.0F, -2.0F, -2.0F, 4, 8, 4).pose(0.0F, 3.0F, -1.0F, -0.75F, 0.0F, 0.0F));
        this.leg0 = new Part(this.model).box(0, 22, -2.0F, 0.0F, -2.0F, 4, 12, 4).pose(-2.0F, 12.0F, 0.0F);
        this.leg1 = new Part(this.model).box(0, 22, -2.0F, 0.0F, -2.0F, 4, 12, 4).pose(2.0F, 12.0F, 0.0F);
        this.shadowSize = 0.5F;
    }

    public static ResourceLocation skinTexture(String skin) {
        return EduMod.id("textures/entity/npc/" + skin + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(NpcEntity npc) {
        return skinTexture(npc.getSkin());
    }

    @Override
    public void doRender(NpcEntity npc, double x, double y, double z, float entityYaw, float partialTicks) {
        // the body faces the NPC's own direction; the head looks where the NPC is looking
        float bodyYaw = npc.prevRotationYaw + MathHelper.wrapDegrees(npc.rotationYaw - npc.prevRotationYaw) * partialTicks;
        float head = Float.isNaN(npc.headYaw) ? bodyYaw
            : (Float.isNaN(npc.headYawO) ? npc.headYaw : npc.headYawO) + MathHelper.wrapDegrees(npc.headYaw - (Float.isNaN(npc.headYawO) ? npc.headYaw : npc.headYawO)) * partialTicks;
        float headYaw = MathHelper.clamp(MathHelper.wrapDegrees(head - bodyYaw), -75.0F, 75.0F);
        float headPitch = npc.headPitchO + (npc.headPitch - npc.headPitchO) * partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        GlStateManager.translate(0.0F, -1.501F, 0.0F);
        this.bindEntityTexture(npc);
        this.head.rotateAngleY = (float) Math.toRadians(headYaw);
        this.head.rotateAngleX = (float) Math.toRadians(headPitch);
        this.body.render(0.0625F);
        this.leg0.render(0.0625F);
        this.leg1.render(0.0625F);
        GlStateManager.popMatrix();
        super.doRender(npc, x, y, z, entityYaw, partialTicks);
    }
}
