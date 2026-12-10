package edu.chemistry.network;

import edu.chemistry.EduMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: one of the mod's values ("education_features", "immutable_world", "world_builder"). Minecraft 1.20.1
 * has no packet for game rule values, so this small packet does that job.
 */
public record EduSyncPayload(String name, boolean value) implements EduPayload {
    public static final ResourceLocation ID = EduMod.id("sync");

    public static EduSyncPayload read(FriendlyByteBuf buf) {
        return new EduSyncPayload(buf.readUtf(), buf.readBoolean());
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.name);
        buf.writeBoolean(this.value);
    }
}
