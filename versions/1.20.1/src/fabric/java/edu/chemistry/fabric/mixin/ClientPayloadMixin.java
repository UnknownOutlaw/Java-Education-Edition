package edu.chemistry.fabric.mixin;

import edu.chemistry.network.EduNetwork;
import edu.chemistry.network.EduPayload;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric: the mod's packets from the server go to the client's handler (Code Builder's to the MakeCode editor, the sync
 * packet to the rules it carries). This runs once the game has moved the packet onto the client thread.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPayloadMixin {
    @Inject(method = "handleCustomPayload", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void edu$payload(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        FriendlyByteBuf buf = packet.getData();
        try {
            EduPayload payload = EduNetwork.read(packet.getIdentifier(), buf);
            if (payload == null) return;
            EduNetwork.clientHandler.accept(payload);
            ci.cancel();
        } finally {
            buf.release();
        }
    }
}
