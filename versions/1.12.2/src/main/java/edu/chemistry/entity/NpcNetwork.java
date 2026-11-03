package edu.chemistry.entity;

import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.network.EduNetwork;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;

/** NPC messages from the client: talking to it, its buttons, and World Builders saving their edits. */
public final class NpcNetwork {
    public static final String OPEN = "npc_open";
    public static final String CLOSE = "npc_close";
    public static final String BUTTON = "npc_button";
    public static final String EDIT = "npc_edit";
    private static final double REACH = 16.0;

    public static void register() {
        EduNetwork.onServer(OPEN, (p, t) -> withNpc(p, t, npc -> run(p, npc, NpcEntity.NpcAction.ON_ENTER, -1)));
        EduNetwork.onServer(CLOSE, (p, t) -> withNpc(p, t, npc -> run(p, npc, NpcEntity.NpcAction.ON_EXIT, -1)));
        EduNetwork.onServer(BUTTON, (p, t) -> withNpc(p, t, npc -> run(p, npc, NpcEntity.NpcAction.BUTTON, t.getInteger("index"))));
        EduNetwork.onServer(EDIT, (p, t) -> withNpc(p, t, npc -> edit(p, npc, t)));
    }

    public static NBTTagCompound message(NpcEntity npc) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("npc", npc.getEntityId());
        return t;
    }

    public static NBTTagCompound editMessage(NpcEntity npc, String name, String skin, String dialog, List<NpcEntity.NpcAction> actions) {
        NBTTagCompound t = message(npc);
        t.setString("name", name);
        t.setString("skin", skin);
        t.setString("dialog", dialog);
        t.setString("actions", NpcEntity.NpcAction.listToJson(actions).toString());
        return t;
    }

    private static void withNpc(EntityPlayerMP player, NBTTagCompound t, java.util.function.Consumer<NpcEntity> action) {
        if (!EduRules.enabled(player.world)) return;
        Entity e = player.world.getEntityByID(t.getInteger("npc"));
        if (!(e instanceof NpcEntity) || player.getDistanceSq(e) > REACH * REACH) return;
        action.accept((NpcEntity) e);
    }

    private static void edit(EntityPlayerMP player, NpcEntity npc, NBTTagCompound t) {
        if (!EduPermissions.isWorldBuilder(player)) return;
        String name = t.getString("name");
        npc.setCustomNameTag(name.trim().isEmpty() ? "NPC" : name.length() > 64 ? name.substring(0, 64) : name);
        if (t.hasKey("skin")) npc.setSkin(t.getString("skin"));
        if (t.hasKey("dialog")) npc.setDialog(t.getString("dialog"));
        if (t.hasKey("actions")) npc.setActions(NpcEntity.NpcAction.listFromJson(t.getString("actions")));
    }

    /**
     * Runs an NPC's commands like Bedrock: as the NPC, at the NPC, with @initiator meaning the player who talked to it.
     * Each line of a command action is one command.
     */
    private static void run(EntityPlayerMP player, NpcEntity npc, String mode, int index) {
        List<NpcEntity.NpcAction> actions = npc.getActions();
        MinecraftServer server = player.getServer();
        if (server == null) return;
        for (int i = 0; i < actions.size(); i++) {
            NpcEntity.NpcAction action = actions.get(i);
            if (action.url || !action.mode.equals(mode)) continue;
            if (index >= 0 && i != index) continue;
            for (String line : action.text.split("\n")) {
                String command = line.trim();
                if (command.startsWith("/")) command = command.substring(1);
                if (command.isEmpty()) continue;
                command = command.replace("@initiator", player.getName());
                server.getCommandManager().executeCommand(npc, command);
            }
        }
    }

    private NpcNetwork() {
    }
}
