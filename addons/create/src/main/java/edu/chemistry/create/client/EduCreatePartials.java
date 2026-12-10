package edu.chemistry.create.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import edu.chemistry.create.EduCreate;
import edu.chemistry.create.registry.EduCreateBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The machines' turning parts (models/block/&lt;machine&gt;/rotor.json, made in Blockbench). They're drawn apart from the
 * block so they can spin, the way Create draws its Millstone's cog.
 */
public final class EduCreatePartials {
    public static final PartialModel REDUCER_ROTOR = rotor("mechanical_reducer");
    public static final PartialModel COMPOUNDER_ROTOR = rotor("mechanical_compounder");

    private static PartialModel rotor(String machine) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(EduCreate.MOD_ID, "block/" + machine + "/rotor"));
    }

    public static PartialModel rotorFor(BlockState state) {
        return state.is(EduCreateBlocks.MECHANICAL_COMPOUNDER.get()) ? COMPOUNDER_ROTOR : REDUCER_ROTOR;
    }

    /** Partial models have to exist before models load, so this runs from the mod's constructor. */
    public static void init() {
    }

    private EduCreatePartials() {
    }
}
