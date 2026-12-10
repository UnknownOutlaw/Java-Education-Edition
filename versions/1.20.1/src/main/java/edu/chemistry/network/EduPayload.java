package edu.chemistry.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * One of the mod's packets. Minecraft 1.20.1 sends custom packets as a channel id plus raw bytes (it has no payload
 * types of its own), so each payload names its channel and writes itself; {@link EduNetwork#read} reads them back.
 */
public interface EduPayload {
    ResourceLocation id();

    void write(FriendlyByteBuf buf);
}
