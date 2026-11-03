package edu.chemistry.code;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import edu.chemistry.agent.AgentDirection;
import edu.chemistry.agent.AgentEntity;
import edu.chemistry.agent.Agents;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

/**
 * The Agent's actions for MakeCode ("action:agent" requests): each is done at once in the world, and its answer is
 * sent when the Agent's step would be over, so programs move it at Education's pace instead of all in one tick.
 */
public final class AgentActions {
    /** an action's answer: Bedrock's action number and body, and how many ticks to wait before sending it */
    public static final class Outcome {
        public final int action;
        public final String name;
        public final JsonObject body;
        public final int delay;

        Outcome(int action, String name, JsonObject body, int delay) {
            this.action = action;
            this.name = name;
            this.body = body;
            this.delay = delay;
        }
    }

    /** the player's Agent, made beside them if they have none; null while it's loading or can't be made */
    static AgentEntity agentFor(EntityPlayerMP player) {
        Agents.Lookup found = Agents.lookup(player);
        if (found.agent != null) return found.agent;
        if (found.loading) return null;
        Agents.summon(player, (WorldServer) player.world, new Vec3d(Math.floor(player.posX) + 0.5, Math.floor(player.posY),
            Math.floor(player.posZ) + 0.5), player.getHorizontalFacing());
        return Agents.find(player);
    }

    private static AgentDirection direction(String word) {
        for (AgentDirection d : AgentDirection.values()) {
            if (d.word.equals(word.toLowerCase(Locale.ROOT))) return d;
        }
        return null;
    }

    private static JsonObject result(boolean ok) {
        JsonObject o = new JsonObject();
        o.addProperty("result", ok);
        return o;
    }

    private static final Set<String> ACTIONS = new HashSet<>(Arrays.asList("move", "turn", "attack", "destroy", "till", "interact",
        "dropall", "detect", "detectredstone", "place", "drop", "transfer", "collect", "inspect", "inspectdata", "getitemcount",
        "getitemspace", "getitemdetail"));

    /** whether "agent <verb>" is one of the Agent's actions (answered when its step is over), not an ordinary command */
    static boolean isAction(String verb) {
        return ACTIONS.contains(verb.toLowerCase(Locale.ROOT));
    }

    private interface DirectionalAction {
        boolean run(AgentDirection direction);
    }

    private static Outcome directional(String word, int action, String name, int delay, DirectionalAction run) {
        AgentDirection d = direction(word);
        if (d == null) return null;
        return new Outcome(action, name, result(run.run(d)), delay);
    }

    /** does an Agent action; null if the request makes no sense (unknown action or arguments) */
    public static Outcome act(EntityPlayerMP player, List<String> args) {
        AgentEntity agent = agentFor(player);
        if (agent == null) return null;
        String verb = BedrockCommands.arg(args, 0, "").toLowerCase(Locale.ROOT);
        String a1 = BedrockCommands.arg(args, 1, "");
        Outcome out;
        switch (verb) {
            case "move": {
                AgentDirection d = direction(a1);
                if (d == null) return null;
                boolean moved = agent.move(d);
                JsonObject body = result(moved);
                body.addProperty("status", moved ? 2 : 1);
                out = new Outcome(14, "move", body, 8);
                break;
            }
            case "turn": {
                boolean right = a1.equalsIgnoreCase("right");
                if (!right && !a1.equalsIgnoreCase("left")) return null;
                agent.turn(right);
                out = new Outcome(18, "turn", result(true), 6);
                break;
            }
            case "attack":
                out = directional(a1, 1, "attack", 8, agent::attack);
                break;
            case "destroy":
                out = directional(a1, 3, "destroy", 8, agent::destroy);
                break;
            case "till":
                out = directional(a1, 16, "till", 8, agent::till);
                break;
            case "interact":
                out = directional(a1, 13, "interact", 8, agent::interactWith);
                break;
            case "dropall":
                out = directional(a1, 7, "dropAll", 6, agent::dropAll);
                break;
            case "detect":
                out = directional(a1, 5, "detectObstacle", 1, agent::detect);
                break;
            case "detectredstone":
                out = directional(a1, 4, "detectRedstone", 1, agent::detectRedstone);
                break;
            case "place": {
                // place slot direction
                AgentDirection d = direction(BedrockCommands.arg(args, 2, ""));
                if (d == null || !BedrockCommands.isInt(a1)) return null;
                out = new Outcome(15, "placeBlock", result(agent.place(Integer.parseInt(a1) - 1, d)), 8);
                break;
            }
            case "drop": {
                // drop slot quantity direction
                AgentDirection d = direction(BedrockCommands.arg(args, 3, ""));
                String qty = BedrockCommands.arg(args, 2, "1");
                if (d == null || !BedrockCommands.isInt(a1) || !BedrockCommands.isInt(qty)) return null;
                out = new Outcome(6, "drop", result(agent.drop(Integer.parseInt(a1) - 1, Math.max(1, Integer.parseInt(qty)), d)), 6);
                break;
            }
            case "transfer": {
                // transfer from quantity to
                String qty = BedrockCommands.arg(args, 2, "1");
                String to = BedrockCommands.arg(args, 3, "");
                if (!BedrockCommands.isInt(a1) || !BedrockCommands.isInt(qty) || !BedrockCommands.isInt(to)) return null;
                out = new Outcome(17, "transferItemTo",
                    result(agent.transfer(Integer.parseInt(a1) - 1, Integer.parseInt(qty), Integer.parseInt(to) - 1)), 4);
                break;
            }
            case "collect": {
                Item only = null;
                if (!a1.equalsIgnoreCase("all")) {
                    BedrockNames.Ref ref = BedrockNames.item(a1, 0);
                    only = ref == null ? null : Item.getByNameOrId(ref.id);
                    if (only == null) {
                        out = new Outcome(2, "collect", result(false), 2);
                        break;
                    }
                }
                out = new Outcome(2, "collect", result(agent.collect(only)), 6);
                break;
            }
            case "inspect":
            case "inspectdata": {
                AgentDirection d = direction(a1);
                if (d == null) return null;
                BedrockNames.Ref block = BedrockNames.bedrock(player.world.getBlockState(agent.target(d)));
                JsonObject body = result(true);
                JsonObject b = new JsonObject();
                b.addProperty("id", block.id);
                b.addProperty("aux", block.aux);
                body.add("block", b);
                boolean plain = verb.equals("inspect");
                out = new Outcome(plain ? 8 : 9, plain ? "inspect" : "inspectData", body, 2);
                break;
            }
            case "getitemcount":
            case "getitemspace":
            case "getitemdetail": {
                if (!BedrockCommands.isInt(a1)) return null;
                int slot = Integer.parseInt(a1) - 1;
                if (slot < 0 || slot >= AgentEntity.SLOTS) return null;
                ItemStack stack = agent.inventory().getStackInSlot(slot);
                JsonObject body = result(true);
                JsonObject item = new JsonObject();
                int action;
                String name;
                if (verb.equals("getitemcount")) {
                    item.addProperty("count", stack.getCount());
                    action = 10;
                    name = "inspectItemCount";
                } else if (verb.equals("getitemspace")) {
                    item.addProperty("freeStackSize", stack.isEmpty() ? 64 : stack.getMaxStackSize() - stack.getCount());
                    action = 12;
                    name = "inspectItemSpace";
                } else {
                    BedrockNames.Ref ref = stack.isEmpty() ? null : BedrockNames.bedrock(stack);
                    item.addProperty("id", ref == null ? "air" : ref.id);
                    item.addProperty("aux", ref == null ? 0 : ref.aux);
                    item.addProperty("stackSize", stack.getCount());
                    action = 11;
                    name = "inspectItemDetail";
                }
                body.add("item", item);
                out = new Outcome(action, name, body, 1);
                break;
            }
            default:
                return null;
        }
        if (out != null && out.delay > 2 && out.body.has("result") && !out.body.get("result").getAsBoolean()) agent.shrug();
        return out;
    }

    /** an Agent action that came as a normal command: done, and answered at once */
    static BedrockCommands.Result runNow(EntityPlayerMP player, List<String> args) {
        Outcome out = act(player, args);
        if (out == null) return BedrockCommands.Result.fail(BedrockCommands.FAILED_TO_PARSE, "Syntax error: agent " + String.join(" ", args));
        BedrockCommands.Result r = BedrockCommands.Result.ok("Agent " + out.name + " done");
        for (Map.Entry<String, JsonElement> e : out.body.entrySet()) r.extra.add(e.getKey(), e.getValue());
        return r;
    }

    private AgentActions() {
    }
}
