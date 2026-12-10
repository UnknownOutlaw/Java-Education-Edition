package edu.chemistry.create;

import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.stress.BlockStressValues;
import edu.chemistry.create.registry.EduCreateBlocks;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Education Edition: Create. Two machines, the Mechanical Reducer and the Mechanical Compounder, plus Create recipes
 * (data/edu_create/recipe, made by generate_recipes.py) for the Mechanical Mixer and the Crushing Wheels.
 */
@Mod(EduCreate.MOD_ID)
public final class EduCreate {
    public static final String MOD_ID = "edu_create";
    /** stress units each machine uses per RPM, the same as Create's Millstone */
    public static final double STRESS_IMPACT = 4.0;

    public EduCreate(IEventBus modBus) {
        EduCreateBlocks.register(modBus);
        if (FMLEnvironment.dist.isClient()) {
            edu.chemistry.create.client.EduCreatePartials.init();
        }
        modBus.addListener(EduCreate::setup);
        modBus.addListener(EduCreate::capabilities);
        modBus.addListener(EduCreate::creativeTab);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (Block block : new Block[] {EduCreateBlocks.MECHANICAL_REDUCER.get(), EduCreateBlocks.MECHANICAL_COMPOUNDER.get()}) {
                BlockStressValues.IMPACTS.register(block, () -> STRESS_IMPACT);
            }
        });
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EduCreateBlocks.MECHANICAL_REDUCER_BE.get(), (be, side) -> be.capabilityFor(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EduCreateBlocks.MECHANICAL_COMPOUNDER_BE.get(), (be, side) -> be.capabilityFor(side));
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(AllCreativeModeTabs.BASE_CREATIVE_TAB.getKey())) {
            event.accept(EduCreateBlocks.MECHANICAL_REDUCER_ITEM.get());
            event.accept(EduCreateBlocks.MECHANICAL_COMPOUNDER_ITEM.get());
        }
    }
}
