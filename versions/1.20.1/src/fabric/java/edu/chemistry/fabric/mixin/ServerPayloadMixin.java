package edu.chemistry.fabric.mixin;

import edu.chemistry.code.CodeConnection;
import edu.chemistry.code.CodePayload;
import edu.chemistry.network.EduNetwork;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric: Code Builder packets from the player's MakeCode editor. They arrive on the network thread, so they're read
 * here and handled on the server thread.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPayloadMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void edu$codeBuilder(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!CodePayload.ID.equals(packet.getIdentifier())) return;
        if (!(EduNetwork.read(packet.getIdentifier(), packet.getData()) instanceof CodePayload code)) return;
        ServerPlayer player = this.player;
        player.getServer().execute(() -> CodeConnection.receive(player, code.json()));
        ci.cancel();
    }
}
