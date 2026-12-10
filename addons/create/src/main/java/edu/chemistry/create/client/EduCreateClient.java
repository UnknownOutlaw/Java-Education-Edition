package edu.chemistry.create.client;

import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import edu.chemistry.create.EduCreate;
import edu.chemistry.create.registry.EduCreateBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = EduCreate.MOD_ID, value = Dist.CLIENT)
public final class EduCreateClient {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(EduCreateBlocks.MECHANICAL_REDUCER_BE.get(), ChemistryMachineRenderer::new);
        event.registerBlockEntityRenderer(EduCreateBlocks.MECHANICAL_COMPOUNDER_BE.get(), ChemistryMachineRenderer::new);
    }

    /** With Flywheel on, the rotor is drawn as a Flywheel visual like Create's own Millstone cog. */
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        SimpleBlockEntityVisualizer.builder(EduCreateBlocks.MECHANICAL_REDUCER_BE.get())
            .factory(SingleAxisRotatingVisual.of(EduCreatePartials.REDUCER_ROTOR))
            .skipVanillaRender(be -> false)
            .apply();
        SimpleBlockEntityVisualizer.builder(EduCreateBlocks.MECHANICAL_COMPOUNDER_BE.get())
            .factory(SingleAxisRotatingVisual.of(EduCreatePartials.COMPOUNDER_ROTOR))
            .skipVanillaRender(be -> false)
            .apply();
    }

    private EduCreateClient() {
    }
}
