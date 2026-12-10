package edu.chemistry.create.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import edu.chemistry.create.machine.ChemistryMachineBlockEntity;
import edu.chemistry.create.machine.MechanicalReducerBlockEntity;
import net.minecraft.client.Minecraft;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The machine's turning rotor (when Flywheel isn't drawing it), the Compounder's filter, and behind the Reducer's glass
 * the item it's breaking down.
 */
public class ChemistryMachineRenderer<T extends ChemistryMachineBlockEntity> extends KineticBlockEntityRenderer<T> {
    public ChemistryMachineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        FilteringRenderer.renderOnBlockEntity(be, partialTicks, ms, buffer, light, overlay);
        if (be instanceof MechanicalReducerBlockEntity reducer) renderReducing(reducer, partialTicks, ms, buffer, light, overlay);
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(T be, BlockState state) {
        return CachedBuffers.partial(EduCreatePartials.rotorFor(state), state);
    }

    /**
     * The item being broken down sits on the blades and turns with them. While a job runs it shakes, sinks into the
     * blades and shrinks away, and the crumbs fly off it (MechanicalReducerBlockEntity.spawnParticles).
     */
    private static void renderReducing(MechanicalReducerBlockEntity be, float partialTicks, PoseStack ms,
                                       MultiBufferSource buffer, int light, int overlay) {
        ItemStack stack = be.inputInv.getStackInSlot(0);
        if (stack.isEmpty()) return;
        float progress = be.progress(partialTicks);
        boolean working = be.timer > 0 && be.getSpeed() != 0;
        float time = (be.getLevel().getGameTime() % 10000) + partialTicks;
        float shake = working ? 0.012f : 0;

        ms.pushPose();
        // it starts resting on the blades (their tops are 7 pixels up) and sinks into them as it shrinks
        ms.translate(0.5 + Mth.sin(time * 2.3f) * shake, (9.3f - 2f * progress) / 16f, 0.5 + Mth.cos(time * 1.9f) * shake);
        ms.mulPose(Axis.YP.rotation(getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y)));
        if (working) ms.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.9f) * 12));
        float scale = 0.3f * (1 - 0.7f * progress); // about 5 pixels across to start
        ms.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, overlay, ms, buffer,
            be.getLevel(), 0);
        ms.popPose();
    }
}
