package edu.chemistry.forge;

import edu.chemistry.EduMod;
import edu.chemistry.code.CodeConnection;
import edu.chemistry.code.CodePayload;
import edu.chemistry.network.EduNetwork;
import edu.chemistry.network.EduPayload;
import edu.chemistry.network.EduSyncPayload;
import edu.chemistry.registry.EduRegistration;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Forge's entry point. The registrations run in Forge's registration event for each registry (Forge only lets a
 * registry be added to during its own event), and the mod's packets go through a Forge network channel.
 */
@Mod(EduMod.MOD_ID)
public final class EduForge {
    private static final String PROTOCOL = "1";

    public EduForge() {
        EduMod.loader = EduMod.Loader.FORGE;
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((RegisterEvent event) -> EduRegistration.register(event.getRegistryKey()));
        modBus.addListener((FMLCommonSetupEvent event) -> EduRegistration.checkDone());

        // the mod is optional on the other side: a server without it (or a player without it) still connects
        SimpleChannel channel = NetworkRegistry.newSimpleChannel(EduMod.id("main"), () -> PROTOCOL,
            remote -> true, remote -> true);
        channel.messageBuilder(CodePayload.class, 0)
            .encoder(CodePayload::write).decoder(CodePayload::read)
            .consumerMainThread((CodePayload payload, Supplier<NetworkEvent.Context> context) -> {
                ServerPlayer sender = context.get().getSender();
                if (sender != null) CodeConnection.receive(sender, payload.json());
                else EduNetwork.clientHandler.accept(payload);
            })
            .add();
        channel.messageBuilder(EduSyncPayload.class, 1, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(EduSyncPayload::write).decoder(EduSyncPayload::read)
            .consumerMainThread((EduSyncPayload payload, Supplier<NetworkEvent.Context> context) -> EduNetwork.clientHandler.accept(payload))
            .add();
        EduNetwork.toClient = (EduPayload payload) -> channel.toVanillaPacket(payload, NetworkDirection.PLAY_TO_CLIENT);
        EduNetwork.toServer = (EduPayload payload) -> channel.toVanillaPacket(payload, NetworkDirection.PLAY_TO_SERVER);

        if (FMLEnvironment.dist == Dist.CLIENT) EduForgeClient.init(modBus);
    }
}
