package edu.chemistry.client.render;

import edu.chemistry.EduMod;
import edu.chemistry.agent.AgentEntity;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

/**
 * Education's Agent with its own texture, animated like Education's: it bobs gently and sways its long arms while
 * idle, marches when it steps, swings its arm when it works, shrugs when it can't do something, and turns its head to
 * watch players nearby.
 */
public class AgentRenderer extends Render<AgentEntity> {
    private static final ResourceLocation TEXTURE = EduMod.id("textures/entity/agent.png");
    private static final float SWING_TICKS = 12.0F;
    private static final float SHRUG_SECONDS = 1.5F;
    private static final float DEG = (float) (Math.PI / 180.0);

    private final ModelBase model = Part.model(32, 32);
    private final Part body;
    private final Part head;
    private final Part leftArm;
    private final Part rightArm;
    private final Part leftLeg;
    private final Part rightLeg;

    public AgentRenderer(RenderManager manager) {
        super(manager);
        this.body = new Part(this.model).box(0, 12, -4.0F, 15.0F, -2.0F, 8, 4, 4).box(0, 20, -3.0F, 19.0F, -2.0F, 6, 2, 4).pose(0, 0, 0);
        this.head = new Part(this.model).box(0, 0, -3.0F, -7.0F, -2.2F, 6, 7, 5).box(17, 1, -1.0F, -3.0F, -3.2F, 2, 3, 1).pose(0.0F, 15.0F, -0.8F);
        this.leftArm = new Part(this.model).box(24, 11, -1.0F, 0.0F, -1.0F, 2, 9, 2).pose(5.0F, 15.0F, 0.0F);
        this.rightArm = new Part(this.model).box(24, 0, -1.0F, 0.0F, -1.0F, 2, 9, 2).pose(-5.0F, 15.0F, 0.0F);
        this.leftLeg = new Part(this.model).box(8, 26, -0.9F, 0.0F, -1.0F, 2, 3, 2).pose(1.9F, 21.0F, 0.0F);
        this.rightLeg = new Part(this.model).box(0, 26, -1.1F, 0.0F, -1.0F, 2, 3, 2).pose(-1.9F, 21.0F, 0.0F);
        this.body.child(this.head).child(this.leftArm).child(this.rightArm).child(this.leftLeg).child(this.rightLeg);
        this.shadowSize = 0.3F;
    }

    @Override
    protected ResourceLocation getEntityTexture(AgentEntity agent) {
        return TEXTURE;
    }

    @Override
    public void doRender(AgentEntity agent, double x, double y, double z, float entityYaw, float partialTicks) {
        float bodyYaw = agent.prevRotationYaw + MathHelper.wrapDegrees(agent.rotationYaw - agent.prevRotationYaw) * partialTicks;
        float age = agent.ticksExisted + partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        GlStateManager.translate(0.0F, -1.501F, 0.0F);
        for (Part p : new Part[] {this.body, this.head, this.leftArm, this.rightArm, this.leftLeg, this.rightLeg}) p.reset();
        this.pose(agent, age, partialTicks);
        this.bindEntityTexture(agent);
        this.body.render(0.0625F);
        GlStateManager.popMatrix();
        super.doRender(agent, x, y, z, entityYaw, partialTicks);
    }

    private static float sinDeg(float degrees) {
        return MathHelper.sin(degrees * DEG);
    }

    private static float cosDeg(float degrees) {
        return MathHelper.cos(degrees * DEG);
    }

    /** Bedrock rotations (degrees) to a Java part: x as is, y turned the other way, z as is */
    private static void rotate(Part part, float x, float y, float z) {
        part.rotateAngleX = x * DEG;
        part.rotateAngleY = -y * DEG;
        part.rotateAngleZ = z * DEG;
    }

    private static float lerp(float f, float a, float b) {
        return a + (b - a) * f;
    }

    private void pose(AgentEntity agent, float age, float partialTicks) {
        float t = age / 20.0F;
        float armZ = (cosDeg(t * 114.6F) + 1.0F) * 1.15F;
        float armXFactor = sinDeg(t * 80.0F) * 4.6F;
        float legXFactor = sinDeg(t * 46.0F) * 1.15F;
        float hovering = agent.hovering ? 1.0F : 0.0F;
        float easeIn = Math.min(1.0F, age / 20.0F);
        float walk = lerp(partialTicks, agent.walkDistO, agent.walkDist);
        float speed = lerp(partialTicks, agent.moveSpeedO, agent.moveSpeed);

        // animation.agent.move (it plays all the time; standing still it's the idle sway)
        float stride = (Math.abs(MathHelper.positiveModulo(walk, 13.0F) - 6.5F) - 3.25F) / 3.25F;
        this.body.rotationPointY -= easeIn * (sinDeg(t * 114.6F) + 1.0F) * 1.12F;
        rotate(this.leftArm, (-0.2F + 1.5F * stride) * speed * 57.3F - armXFactor, 0.0F, -armZ);
        rotate(this.rightArm, (-0.2F - 1.5F * stride) * speed * 57.3F + armXFactor, 0.0F, armZ);
        rotate(this.leftLeg, -1.5F * stride * speed * 57.3F + hovering * legXFactor, 0.0F, 0.0F);
        rotate(this.rightLeg, 1.5F * stride * speed * 57.3F - hovering * legXFactor, 0.0F, 0.0F);

        // looking at a player nearby
        this.head.rotateAngleY = lerp(partialTicks, agent.headYawO, agent.headYaw) * DEG;
        this.head.rotateAngleX = lerp(partialTicks, agent.headPitchO, agent.headPitch) * DEG;

        float animTime = age - agent.animStart;
        if (agent.animKind == AgentEntity.ANIM_SWING && animTime < SWING_TICKS) {
            // the right arm chops down from over its head
            float p = Math.max(0.0F, animTime) / SWING_TICKS;
            float weight = Math.min(1.0F, Math.min(p * 4.0F, (1.0F - p) * 4.0F));
            float swing = (-2.0F + 1.5F * (Math.abs(p - 0.5F) * 4.0F - 1.0F)) * 57.3F;
            this.rightArm.rotateAngleX = lerp(weight, this.rightArm.rotateAngleX / DEG, swing) * DEG;
        } else if (agent.animKind == AgentEntity.ANIM_SHRUG && animTime < SHRUG_SECONDS * 20.0F) {
            this.shrug(Math.max(0.0F, animTime) / 20.0F);
        }
    }

    private static final float[] HEAD_TIMES = {0.3333F, 0.5833F, 0.8333F, 1.0417F, 1.2917F, 1.5F};
    private static final float[][] HEAD_ROT = {{0, 0, 0}, {0, 0, 0}, {0, 72.5F, 0}, {0, 0, 0}, {0, -62.5F, 0}, {0, 0, 0}};
    private static final float[] ARM_TIMES = {0.0F, 0.25F, 0.625F, 0.75F, 0.9583F, 1.1667F};
    private static final float[][] LEFT_ARM_ROT = {{0, 0, 0}, {-64.03195F, -33.38529F, 26.32435F}, {0, 0, 0}, {0, 0, 0}, {0, 0, -10}, {0, 0, 0}};
    private static final float[][] RIGHT_ARM_ROT = {{0, 0, 0}, {-58.25703F, 25.73828F, -15.06695F}, {0, 0, 0}, {0, 0, 0}, {0, 0, 10}, {0, 0, 0}};
    private static final float[] ARM_POS_TIMES = {0.75F, 0.9583F, 1.1667F};
    private static final float[][] ARM_POS = {{0, 0, 0}, {0, 1, 0}, {0, 0, 0}};

    /** arms up and out, a lift of the shoulders and a shake of the head */
    private void shrug(float seconds) {
        float[] head = keyframe(HEAD_TIMES, HEAD_ROT, seconds);
        this.head.rotateAngleY -= head[1] * DEG;
        float[] left = keyframe(ARM_TIMES, LEFT_ARM_ROT, seconds);
        float[] right = keyframe(ARM_TIMES, RIGHT_ARM_ROT, seconds);
        rotate(this.leftArm, left[0], left[1], left[2]);
        rotate(this.rightArm, right[0], right[1], right[2]);
        float lift = keyframe(ARM_POS_TIMES, ARM_POS, seconds)[1];
        this.leftArm.rotationPointY -= lift;
        this.rightArm.rotationPointY -= lift;
    }

    private static float[] keyframe(float[] times, float[][] values, float t) {
        if (t <= times[0]) return values[0];
        for (int i = 1; i < times.length; i++) {
            if (t <= times[i]) {
                float f = (t - times[i - 1]) / (times[i] - times[i - 1]);
                float[] a = values[i - 1];
                float[] b = values[i];
                return new float[] {lerp(f, a[0], b[0]), lerp(f, a[1], b[1]), lerp(f, a[2], b[2])};
            }
        }
        return values[values.length - 1];
    }
}
