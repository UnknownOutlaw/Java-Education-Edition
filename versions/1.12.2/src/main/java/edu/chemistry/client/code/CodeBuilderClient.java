package edu.chemistry.client.code;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.chemistry.EduMod;
import edu.chemistry.EduRules;
import edu.chemistry.code.CodeConnection;
import edu.chemistry.network.EduNetwork;
import java.io.IOException;
import java.net.URI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import org.lwjgl.input.Keyboard;

/**
 * Code Builder on the player's computer: the C key (Education's Code Builder key) opens the MakeCode editor in the
 * browser, and MakeCode's messages are passed between the editor tabs and the world the player is in.
 */
public final class CodeBuilderClient {
    public static final KeyBinding KEY = new KeyBinding("key.edu.code_builder", Keyboard.KEY_C, "key.categories.misc");
    private static final String PLAYER_JOIN = "{\"header\":{\"requestId\":\"00000000-0000-0000-0000-000000000000\","
        + "\"messagePurpose\":\"event\",\"version\":2,\"eventName\":\"%s\"},\"body\":{}}";

    private static LocalEditorServer server;
    private static boolean inWorld;

    private static final LocalEditorServer.Listener LISTENER = new LocalEditorServer.Listener() {
        @Override
        public void opened(int tab) {
        }

        @Override
        public void message(int tab, String text) {
            Minecraft.getMinecraft().addScheduledTask(() -> fromEditor(tab, text));
        }

        @Override
        public void closed(int tab) {
            Minecraft.getMinecraft().addScheduledTask(() -> {
                // the last tab closed: the programs it was running have stopped
                if (server != null && !server.hasTabs()) toServer("{\"reset\":true}");
            });
        }
    };

    /** every client tick: the key, and telling open editors when a world is joined or left */
    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        while (KEY.isPressed()) open();
        boolean now = mc.getConnection() != null && mc.player != null;
        if (now != inWorld) {
            inWorld = now;
            if (server != null) server.send(-1, String.format(PLAYER_JOIN, now ? "PlayerJoin" : "PlayerLeave"));
        }
    }

    public static void open() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        if (!EduRules.clientEnabled) {
            TextComponentTranslation text = new TextComponentTranslation("message.edu.disabled");
            text.getStyle().setColor(TextFormatting.RED);
            mc.player.sendStatusMessage(text, true);
            return;
        }
        try {
            if (server == null) server = new LocalEditorServer(LISTENER);
            server.start();
        } catch (IOException e) {
            EduMod.LOG.error("Code Builder couldn't start its local server", e);
            TextComponentTranslation text = new TextComponentTranslation("message.edu.code_builder.failed");
            text.getStyle().setColor(TextFormatting.RED);
            mc.player.sendMessage(text);
            return;
        }
        String url = server.url();
        openInBrowser(url);
        TextComponentString link = new TextComponentString(url);
        link.getStyle().setColor(TextFormatting.AQUA).setUnderlined(true).setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
            .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentTranslation("message.edu.code_builder.link")));
        mc.player.sendMessage(new TextComponentTranslation("message.edu.code_builder.opened", link));
    }

    /** the game's own way of opening a link (the same as clicking one in chat) */
    public static void openInBrowser(String url) {
        try {
            Class<?> desktop = Class.forName("java.awt.Desktop");
            Object d = desktop.getMethod("getDesktop").invoke(null);
            desktop.getMethod("browse", URI.class).invoke(d, new URI(url));
        } catch (Throwable t) {
            String os = System.getProperty("os.name", "").toLowerCase();
            try {
                if (os.contains("win")) Runtime.getRuntime().exec(new String[] {"rundll32", "url.dll,FileProtocolHandler", url});
                else if (os.contains("mac")) Runtime.getRuntime().exec(new String[] {"open", url});
                else Runtime.getRuntime().exec(new String[] {"xdg-open", url});
            } catch (IOException e) {
                EduMod.LOG.warn("Couldn't open {}", url, e);
            }
        }
    }

    // ---------------------------------------------------------------- editor -> world

    private static void fromEditor(int tab, String text) {
        JsonObject msg;
        try {
            msg = new JsonParser().parse(text).getAsJsonObject();
        } catch (RuntimeException e) {
            return;
        }
        JsonObject header = msg.has("header") && msg.get("header").isJsonObject() ? msg.getAsJsonObject("header") : new JsonObject();
        String purpose = header.has("messagePurpose") ? header.get("messagePurpose").getAsString() : "";
        if (purpose.startsWith("data:telemetry")) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getConnection() == null || mc.player == null) {
            // not in a world: answer right away so the program doesn't wait forever
            if (purpose.equals("commandRequest") || purpose.equals("action:agent") || purpose.equals("data:file")) {
                String id = header.has("requestId") ? header.get("requestId").getAsString() : "";
                server.send(tab, "{\"header\":{\"requestId\":" + quote(id) + ",\"messagePurpose\":\"commandResponse\",\"version\":2},"
                    + "\"body\":{\"statusCode\":-2147352576,\"statusMessage\":\"Open a world to run your code\"}}");
            }
            return;
        }
        JsonObject wrapper = new JsonObject();
        wrapper.addProperty("t", tab);
        wrapper.add("m", msg);
        toServer(wrapper.toString());
    }

    private static void toServer(String json) {
        if (Minecraft.getMinecraft().getConnection() == null) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("json", json);
        EduNetwork.toServer(CodeConnection.CODE, tag);
    }

    // ---------------------------------------------------------------- world -> editor

    /** a Code Builder packet from the server (on the client thread) */
    public static void fromServer(String json) {
        if (server == null) return;
        try {
            JsonObject wrapper = new JsonParser().parse(json).getAsJsonObject();
            int tab = wrapper.has("t") ? wrapper.get("t").getAsInt() : -1;
            JsonElement m = wrapper.get("m");
            if (m != null) server.send(tab, m.toString());
        } catch (RuntimeException e) {
            // not ours
        }
    }

    /** an event this computer sees first (taking a picture with the camera) */
    public static void localEvent(String eventName) {
        if (server != null && server.hasTabs()) server.send(-1, String.format(PLAYER_JOIN, eventName));
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private CodeBuilderClient() {
    }
}
