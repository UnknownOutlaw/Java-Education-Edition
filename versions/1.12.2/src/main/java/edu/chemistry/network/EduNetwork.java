package edu.chemistry.network;

import edu.chemistry.EduMod;
import io.netty.buffer.ByteBuf;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The mod's own network channel. Every message is a type name and an NBT compound; big ones (Code Builder's messages,
 * photos) are sent in parts, since Minecraft 1.12 only lets a client send 32 KB at a time. Handlers run on the game
 * thread: server handlers are registered by the code that owns the message, client handlers by the client proxy.
 */
public final class EduNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(EduMod.MOD_ID);
    private static final int PART = 30000;
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    private static final Map<String, BiConsumer<EntityPlayerMP, NBTTagCompound>> SERVER = new HashMap<>();
    private static final Map<String, Consumer<NBTTagCompound>> CLIENT = new HashMap<>();
    /** runs a task on the client's game thread (set by the client proxy) */
    public static Consumer<Runnable> clientThread = Runnable::run;

    /** parts received so far: sender (null = server) + message id -> buffer */
    private static final Map<String, ByteArrayOutputStream> PENDING = new HashMap<>();

    public static void init() {
        CHANNEL.registerMessage(ToServer.class, Part.class, 0, Side.SERVER);
        CHANNEL.registerMessage(ToClient.class, Part.class, 1, Side.CLIENT);
    }

    public static void onServer(String type, BiConsumer<EntityPlayerMP, NBTTagCompound> handler) {
        SERVER.put(type, handler);
    }

    public static void onClient(String type, Consumer<NBTTagCompound> handler) {
        CLIENT.put(type, handler);
    }

    public static void toServer(String type, NBTTagCompound data) {
        for (Part p : split(type, data)) CHANNEL.sendToServer(p);
    }

    public static void toPlayer(EntityPlayerMP player, String type, NBTTagCompound data) {
        for (Part p : split(type, data)) CHANNEL.sendTo(p, player);
    }

    public static void toAll(String type, NBTTagCompound data) {
        for (Part p : split(type, data)) CHANNEL.sendToAll(p);
    }

    private static Part[] split(String type, NBTTagCompound data) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", type);
        tag.setTag("data", data);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            CompressedStreamTools.writeCompressed(tag, bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        byte[] all = bytes.toByteArray();
        int parts = Math.max(1, (all.length + PART - 1) / PART);
        int id = NEXT_ID.incrementAndGet();
        Part[] out = new Part[parts];
        for (int i = 0; i < parts; i++) {
            int from = i * PART;
            int to = Math.min(all.length, from + PART);
            byte[] chunk = new byte[to - from];
            System.arraycopy(all, from, chunk, 0, chunk.length);
            out[i] = new Part(id, i, parts, chunk);
        }
        return out;
    }

    /** puts the parts back together; the whole message once its last part has come */
    private static synchronized NBTTagCompound join(String from, Part part) {
        if (part.parts == 1) return read(part.data);
        String key = from + "#" + part.id;
        ByteArrayOutputStream buffer = PENDING.computeIfAbsent(key, k -> new ByteArrayOutputStream());
        if (buffer.size() > 4 << 20) {
            PENDING.remove(key);
            return null;
        }
        buffer.write(part.data, 0, part.data.length);
        if (part.index < part.parts - 1) return null;
        PENDING.remove(key);
        return read(buffer.toByteArray());
    }

    private static NBTTagCompound read(byte[] data) {
        try {
            return CompressedStreamTools.readCompressed(new ByteArrayInputStream(data));
        } catch (IOException e) {
            EduMod.LOG.warn("Couldn't read a message", e);
            return null;
        }
    }

    public static final class Part implements IMessage {
        int id;
        int index;
        int parts;
        byte[] data;

        public Part() {
        }

        Part(int id, int index, int parts, byte[] data) {
            this.id = id;
            this.index = index;
            this.parts = parts;
            this.data = data;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.id = buf.readInt();
            this.index = buf.readShort();
            this.parts = buf.readShort();
            this.data = new byte[buf.readInt()];
            buf.readBytes(this.data);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.id);
            buf.writeShort(this.index);
            buf.writeShort(this.parts);
            buf.writeInt(this.data.length);
            buf.writeBytes(this.data);
        }
    }

    public static final class ToServer implements IMessageHandler<Part, IMessage> {
        @Override
        public IMessage onMessage(Part message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            UUID who = player.getUniqueID();
            NBTTagCompound tag = join(who.toString(), message);
            if (tag == null) return null;
            BiConsumer<EntityPlayerMP, NBTTagCompound> handler = SERVER.get(tag.getString("type"));
            if (handler == null) return null;
            NBTTagCompound data = tag.getCompoundTag("data");
            player.getServerWorld().addScheduledTask(() -> handler.accept(player, data));
            return null;
        }
    }

    public static final class ToClient implements IMessageHandler<Part, IMessage> {
        @Override
        public IMessage onMessage(Part message, MessageContext ctx) {
            NBTTagCompound tag = join("server", message);
            if (tag == null) return null;
            Consumer<NBTTagCompound> handler = CLIENT.get(tag.getString("type"));
            if (handler == null) return null;
            NBTTagCompound data = tag.getCompoundTag("data");
            clientThread.accept(() -> handler.accept(data));
            return null;
        }
    }

    private EduNetwork() {
    }
}
