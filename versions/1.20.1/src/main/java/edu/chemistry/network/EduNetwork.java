package edu.chemistry.network;

import edu.chemistry.code.CodePayload;
import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

/**
 * The mod's own packets (Code Builder's, and the rule sync): how they're sent, and where they go on the client. Fabric
 * sends them as the game's custom payload packets; Forge sends them through its network channel, so its entry point
 * swaps {@link #toClient} and {@link #toServer}. Each loader hands arriving packets to the server or the client's handler.
 */
public final class EduNetwork {
    /** the packet that takes one of the mod's payloads to a client */
    public static Function<EduPayload, Packet<?>> toClient = payload -> new ClientboundCustomPayloadPacket(payload.id(), bytes(payload));
    /** the packet that takes one of the mod's payloads to the server */
    public static Function<EduPayload, Packet<?>> toServer = payload -> new ServerboundCustomPayloadPacket(payload.id(), bytes(payload));
    /** the client's handler for the mod's payloads (on the client thread), set by the client's setup */
    public static Consumer<EduPayload> clientHandler = payload -> {
    };

    private EduNetwork() {
    }

    public static FriendlyByteBuf bytes(EduPayload payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        payload.write(buf);
        return buf;
    }

    /** reads one of the mod's payloads from a custom packet's channel and bytes, or null for any other channel */
    public static @Nullable EduPayload read(ResourceLocation id, FriendlyByteBuf buf) {
        if (CodePayload.ID.equals(id)) return CodePayload.read(buf);
        if (EduSyncPayload.ID.equals(id)) return EduSyncPayload.read(buf);
        return null;
    }
}
