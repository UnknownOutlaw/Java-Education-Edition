package edu.chemistry.registry;

import edu.chemistry.EduMod;
import edu.chemistry.agent.AgentEntity;
import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.entity.IceBombEntity;
import edu.chemistry.entity.NpcEntity;
import edu.chemistry.entity.TripodCameraEntity;
import edu.chemistry.entity.UnderwaterPrimedTnt;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.registries.IForgeRegistry;

public final class EduEntities {
    private static int nextId;

    private static void register(IForgeRegistry<EntityEntry> registry, String name, Class<? extends Entity> type, int range, int interval,
                                 boolean velocity) {
        registry.register(EntityEntryBuilder.create().entity(type).id(EduMod.id(name), nextId++).name(EduMod.MOD_ID + "." + name)
            .tracker(range, interval, velocity).build());
    }

    static void init(IForgeRegistry<EntityEntry> registry) {
        register(registry, "balloon", BalloonEntity.class, 160, 2, true);
        register(registry, "ice_bomb", IceBombEntity.class, 64, 10, true);
        register(registry, "underwater_tnt", UnderwaterPrimedTnt.class, 160, 10, true);
        register(registry, "npc", NpcEntity.class, 160, 3, false);
        register(registry, "tripod_camera", TripodCameraEntity.class, 160, 3, false);
        // Education's Agent: sent to clients every tick so its steps look smooth
        register(registry, "agent", AgentEntity.class, 160, 1, true);
    }

    private EduEntities() {
    }
}
