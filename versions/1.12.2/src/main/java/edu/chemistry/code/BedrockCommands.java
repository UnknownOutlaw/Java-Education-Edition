package edu.chemistry.code;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import edu.chemistry.EduPermissions;
import edu.chemistry.agent.AgentEntity;
import edu.chemistry.agent.Agents;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Runs MakeCode's command lines (Bedrock syntax) in the world and answers the way Education does. Bedrock's commands
 * are written almost exactly like Minecraft 1.12's (old-style /execute, data values, the same selectors), so most only
 * need their block, item and mob names looked up; the ones MakeCode reads answers from (testforblock, querytarget,
 * gettopsolidblock, the time and weather queries, the Agent's position...) are answered here.
 * <p>
 * Commands run with the player's own permissions; the world's host and World Builders get operator commands, so
 * Code Builder works in a world without cheats for them (like Education, where Code Builder needs no cheats).
 */
public final class BedrockCommands {
    public static final int OK = 0;
    public static final int EXECUTION_FAIL = -2147352576;
    public static final int FAILED_TO_PARSE = -2147483648;
    public static final int INVALID_CALL = -2147483642;

    /** a command's answer: Bedrock's status code and message, plus any extra fields for the reply body */
    public static final class Result {
        public final int status;
        public final String message;
        public final JsonObject extra;

        Result(int status, String message, JsonObject extra) {
            this.status = status;
            this.message = message;
            this.extra = extra;
        }

        static Result ok(String message) {
            return new Result(OK, message, new JsonObject());
        }

        static Result fail(String message) {
            return new Result(EXECUTION_FAIL, message, new JsonObject());
        }

        static Result fail(int status, String message) {
            return new Result(status, message, new JsonObject());
        }

        Result with(String key, Object value) {
            if (value instanceof Boolean) this.extra.addProperty(key, (Boolean) value);
            else if (value instanceof Number) this.extra.addProperty(key, (Number) value);
            else if (value instanceof JsonObject) this.extra.add(key, (JsonObject) value);
            else this.extra.addProperty(key, String.valueOf(value));
            return this;
        }
    }

    /** Bedrock's game rules that Minecraft 1.12 has, by their 1.12 names */
    static final Map<String, String> GAME_RULES = new HashMap<>();

    static {
        for (String r : Arrays.asList("doDaylightCycle", "doWeatherCycle", "doMobLoot", "doMobSpawning", "mobGriefing", "doTileDrops",
            "keepInventory", "naturalRegeneration", "commandBlockOutput", "doEntityDrops", "sendCommandFeedback", "showDeathMessages",
            "randomTickSpeed", "spawnRadius", "maxCommandChainLength", "doFireTick", "reducedDebugInfo", "spectatorsGenerateChunks",
            "disableElytraMovementCheck", "maxEntityCramming", "announceAdvancements", "doLimitedCrafting", "logAdminCommands")) {
            GAME_RULES.put(r.toLowerCase(Locale.ROOT), r);
        }
    }

    private static final Map<String, String> EFFECTS = new HashMap<>();
    private static final Map<String, String> ENCHANTMENTS = new HashMap<>();

    static {
        EFFECTS.put("fatal_poison", "poison");
        ENCHANTMENTS.put("binding", "binding_curse");
        ENCHANTMENTS.put("vanishing", "vanishing_curse");
    }

    // ---------------------------------------------------------------- entry

    public static Result run(EntityPlayerMP player, String commandLine) {
        String line = commandLine.trim();
        if (line.startsWith("/")) line = line.substring(1);
        if (line.isEmpty()) return Result.fail(FAILED_TO_PARSE, "Empty command");
        List<String> t = tokens(line);
        String name = t.get(0).toLowerCase(Locale.ROOT);
        try {
            switch (name) {
                case "geteduclientinfo":
                    return Result.ok("").with("isEdu", true).with("companionProtocolVersion", 4).with("isHost", true);
                case "getlocalplayername":
                    return Result.ok("").with("localplayername", playerName(player));
                case "closechat":
                case "position":
                case "enableencryption":
                    return Result.ok("");
                case "agent":
                    return agent(player, t.subList(1, t.size()));
                case "tpagent":
                    return agent(player, Arrays.asList("tp"));
                case "createagent":
                    return agent(player, Arrays.asList("create"));
                case "testforblock":
                    return testForBlock(player, t);
                case "gettopsolidblock":
                    return topSolidBlock(player, t);
                case "querytarget":
                    return queryTarget(player, t);
                case "time":
                    return time(player, t);
                case "weather":
                    return weather(player, t);
                case "toggledownfall":
                    return java(player, player.world.isRaining() ? "weather clear" : "weather rain");
                case "immutableworld":
                    if (!EduPermissions.isHost(player)) return Result.fail("Only the world's host can change Immutable World");
                    return java(player, "gamerule edu:immutable_world " + bool(arg(t, 1, "true")));
                case "structure":
                case "getchunks":
                case "getchunkdata":
                case "codebuilder":
                    return Result.fail(INVALID_CALL, "This command isn't available in Java");
                case "gamerule":
                    if (t.size() > 1 && !GAME_RULES.containsKey(t.get(1).toLowerCase(Locale.ROOT))) {
                        return Result.ok("Game rule " + t.get(1) + " isn't in Java");
                    }
                    return java(player, translate(player, line, t));
                default: {
                    String javaCommand = translate(player, line, t);
                    if (javaCommand == null) return Result.fail(INVALID_CALL, "Unknown block, item or mob in: " + line);
                    return java(player, javaCommand);
                }
            }
        } catch (Exception e) {
            return Result.fail(FAILED_TO_PARSE, "Syntax error: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- translating to 1.12 commands

    /** the 1.12 form of a Bedrock command line, or null if it names a block, item or mob 1.12 doesn't have */
    static String translate(EntityPlayerMP player, String line, List<String> t) {
        String name = t.get(0).toLowerCase(Locale.ROOT);
        switch (name) {
            case "setblock": {
                // setblock x y z block [data] [replace|destroy|keep]
                int i = 4;
                String block = arg(t, i++, "air");
                int data = 0;
                if (isInt(arg(t, i, ""))) data = Integer.parseInt(t.get(i++));
                else if (arg(t, i, "").startsWith("[")) i++;
                BedrockNames.Ref ref = BedrockNames.block(block, data);
                if (ref == null) return null;
                String mode = arg(t, i, "");
                return join("setblock", t.get(1), t.get(2), t.get(3), ref.command(), mode.matches("replace|destroy|keep") ? mode : "");
            }
            case "fill": {
                // fill from to block [data] [replace|destroy|hollow|keep|outline] [replaceBlock] [replaceData]
                int i = 7;
                String block = arg(t, i++, "air");
                int data = 0;
                if (isInt(arg(t, i, ""))) data = Integer.parseInt(t.get(i++));
                else if (arg(t, i, "").startsWith("[")) i++;
                BedrockNames.Ref ref = BedrockNames.block(block, data);
                if (ref == null) return null;
                String mode = arg(t, i++, "replace");
                String coords = String.join(" ", t.subList(1, 7));
                if (mode.equals("replace") && i < t.size()) {
                    String old = t.get(i++);
                    int oldData = isInt(arg(t, i, "")) ? Integer.parseInt(t.get(i)) : -1;
                    BedrockNames.Ref oldRef = BedrockNames.block(old, Math.max(0, oldData));
                    if (oldRef == null) return null;
                    return join("fill", coords, ref.command(), "replace", oldRef.id, oldData >= 0 ? String.valueOf(oldRef.aux) : "");
                }
                return join("fill", coords, ref.command(), mode.matches("replace|destroy|hollow|keep|outline") ? mode : "replace");
            }
            case "clone": {
                // clone begin end destination [replace|masked|filtered] [normal|force|move] [filterBlock] [filterData]
                String coords = String.join(" ", t.subList(1, 10));
                String mask = arg(t, 10, "replace");
                String mode = arg(t, 11, "normal");
                if (mask.equals("filtered")) {
                    BedrockNames.Ref filter = BedrockNames.block(arg(t, 12, "air"), isInt(arg(t, 13, "")) ? Integer.parseInt(t.get(13)) : 0);
                    if (filter == null) return null;
                    return join("clone", coords, "filtered", mode, filter.id, isInt(arg(t, 13, "")) ? String.valueOf(filter.aux) : "");
                }
                return join("clone", coords, mask, mode);
            }
            case "summon": {
                String entity = BedrockNames.entity(arg(t, 1, ""));
                if (entity == null) return null;
                List<String> rest = t.size() >= 5 ? t.subList(2, 5) : Arrays.asList("~", "~", "~");
                return join("summon", entity, String.join(" ", rest));
            }
            case "give": {
                // give target item [amount] [data]
                BedrockNames.Ref item = BedrockNames.item(arg(t, 2, ""), isInt(arg(t, 4, "")) ? Integer.parseInt(t.get(4)) : 0);
                if (item == null) return null;
                int amount = isInt(arg(t, 3, "")) ? Integer.parseInt(t.get(3)) : 1;
                return join("give", selector(player, t.get(1)), item.id, String.valueOf(Math.max(1, amount)), String.valueOf(item.aux), item.nbt);
            }
            case "kill":
                return t.size() > 1 ? join("kill", selector(player, t.get(1))) : "kill @s";
            case "effect": {
                String target = selector(player, arg(t, 1, "@s"));
                String effect = arg(t, 2, "clear");
                if (effect.equals("clear")) return join("effect", target, "clear");
                effect = EFFECTS.containsKey(effect) ? EFFECTS.get(effect) : effect;
                String seconds = arg(t, 3, "30");
                if (seconds.equals("infinite")) seconds = "1000000";
                return join("effect", target, effect, seconds, arg(t, 4, "0"), arg(t, 5, "false"));
            }
            case "enchant": {
                String spell = arg(t, 2, "");
                if (ENCHANTMENTS.containsKey(spell)) spell = ENCHANTMENTS.get(spell);
                return join("enchant", selector(player, arg(t, 1, "@s")), spell, arg(t, 3, "1"));
            }
            case "tp":
            case "teleport": {
                List<String> out = new ArrayList<>();
                for (int i = 1; i < t.size(); i++) {
                    String a = t.get(i);
                    if (a.equals("facing") || a.equals("true") || a.equals("false")) break;
                    out.add(a.startsWith("@") || !isCoordinate(a) ? selector(player, a) : a);
                }
                // just a place: teleport yourself (1.12 wants the target named when the command isn't typed by a player)
                if (!out.isEmpty() && isCoordinate(out.get(0))) out.add(0, "@s");
                return "tp " + String.join(" ", out);
            }
            case "execute":
                return execute(player, line, t);
            case "say":
                return "say " + rest(line, 1);
            case "tell":
            case "w":
            case "msg":
            case "whisper":
                return join("tell", selector(player, arg(t, 1, "@s")), rest(line, 2));
            case "title": {
                String target = selector(player, arg(t, 1, "@s"));
                String kind = arg(t, 2, "title");
                if (kind.equals("clear") || kind.equals("reset")) return join("title", target, kind);
                if (kind.equals("times")) return join("title", target, "times", arg(t, 3, "10"), arg(t, 4, "70"), arg(t, 5, "20"));
                return join("title", target, kind, quote(rest(line, 3)));
            }
            case "gamemode":
                return join("gamemode", gameMode(arg(t, 1, "s")), t.size() > 2 ? selector(player, t.get(2)) : "@s");
            case "difficulty":
                return join("difficulty", difficulty(arg(t, 1, "normal")));
            case "gamerule": {
                if (t.size() < 2) return "gamerule";
                String rule = GAME_RULES.get(t.get(1).toLowerCase(Locale.ROOT));
                return rule == null ? null : join("gamerule", rule, arg(t, 2, ""));
            }
            case "xp":
                return join("xp", arg(t, 1, "0"), t.size() > 2 ? selector(player, t.get(2)) : "@s");
            case "spawnpoint":
                return join("spawnpoint", t.size() > 1 ? selector(player, t.get(1)) : "@s", t.size() > 4 ? String.join(" ", t.subList(2, 5)) : "");
            case "clear":
                if (t.size() > 2) {
                    BedrockNames.Ref item = BedrockNames.item(t.get(2), 0);
                    if (item == null) return null;
                    return join("clear", selector(player, t.get(1)), item.id, arg(t, 3, "-1"), arg(t, 4, ""));
                }
                return join("clear", t.size() > 1 ? selector(player, t.get(1)) : "@s");
            default: {
                // other commands are written the same way in 1.12: just translate the selectors
                StringBuilder sb = new StringBuilder();
                for (String a : t) {
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(a.startsWith("@") ? selector(player, a) : a);
                }
                return sb.toString();
            }
        }
    }

    /**
     * Bedrock's execute: the old form (target position [detect position block data] command) is 1.12's own; the newer
     * form (as / at / positioned / if block ... run) is turned into it.
     */
    private static String execute(EntityPlayerMP player, String line, List<String> t) {
        String second = arg(t, 1, "");
        if (second.matches("as|at|positioned|if|unless|align|anchored|facing|in|run|rotated")) return newExecute(player, line, t);
        String target = selector(player, second);
        String pos = String.join(" ", t.subList(2, Math.min(5, t.size())));
        int next = 5;
        String condition = "";
        if (arg(t, 5, "").equals("detect")) {
            String detectPos = String.join(" ", t.subList(6, 9));
            int data = isInt(arg(t, 10, "")) ? Integer.parseInt(t.get(10)) : 0;
            BedrockNames.Ref block = BedrockNames.block(arg(t, 9, "air"), Math.max(0, data));
            if (block == null) return null;
            condition = " detect " + detectPos + " " + block.id + " " + (data < 0 ? "-1" : String.valueOf(block.aux));
            next = isInt(arg(t, 10, "")) ? 11 : 10;
        }
        String inner = rest(line, next);
        List<String> innerTokens = tokens(inner);
        if (innerTokens.isEmpty()) return null;
        String innerJava = translate(player, inner, innerTokens);
        if (innerJava == null) return null;
        return "execute " + target + " " + pos + condition + " " + innerJava;
    }

    /** the newer /execute's common parts (as, at, positioned, if block, run) as 1.12's nested /execute */
    private static String newExecute(EntityPlayerMP player, String line, List<String> t) {
        String target = "@s";
        String pos = "~ ~ ~";
        String condition = "";
        int i = 1;
        while (i < t.size()) {
            String word = t.get(i);
            if (word.equals("run")) {
                String inner = rest(line, i + 1);
                List<String> innerTokens = tokens(inner);
                if (innerTokens.isEmpty()) return null;
                String innerJava = translate(player, inner, innerTokens);
                if (innerJava == null) return null;
                return "execute " + target + " " + pos + condition + " " + innerJava;
            } else if (word.equals("as") || word.equals("at")) {
                // "at" a target runs at its position: as 1.12 runs at the target's position anyway, both pick the target
                target = selector(player, arg(t, i + 1, "@s"));
                if (word.equals("at")) pos = "~ ~ ~";
                i += 2;
            } else if (word.equals("positioned")) {
                pos = String.join(" ", t.subList(i + 1, Math.min(i + 4, t.size())));
                i += 4;
            } else if (word.equals("if") && arg(t, i + 1, "").equals("block")) {
                String detectPos = String.join(" ", t.subList(i + 2, Math.min(i + 5, t.size())));
                BedrockNames.Ref block = BedrockNames.block(arg(t, i + 5, "air"), 0);
                if (block == null) return null;
                condition = " detect " + detectPos + " " + block.id + " -1";
                i += 6;
            } else {
                return null;
            }
        }
        return null;
    }

    /** Bedrock selectors (@s @p @r @a @e, @c for your Agent) in 1.12's form; their rules are mostly the same */
    static String selector(EntityPlayerMP player, String s) {
        if (!s.startsWith("@") || s.length() < 2) return s;
        char kind = s.charAt(1);
        if (kind == 'c') {
            AgentEntity agent = Agents.find(player);
            return agent != null ? agent.getUniqueID().toString() : "@e[type=edu:agent,c=0]";
        }
        if (kind == 'v') return "@e[type=edu:agent]";
        if (s.startsWith("@initiator")) return "@s";
        String rules = "";
        int open = s.indexOf('[');
        if (open >= 0 && s.endsWith("]")) rules = s.substring(open + 1, s.length() - 1);
        List<String> out = new ArrayList<>();
        for (String pair : splitTop(rules, ',')) {
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            String key = pair.substring(0, eq).trim();
            String value = pair.substring(eq + 1).trim();
            switch (key) {
                case "m": {
                    boolean not = value.startsWith("!");
                    out.add("m=" + (not ? "!" : "") + gameMode(not ? value.substring(1) : value));
                    break;
                }
                case "type": {
                    boolean not = value.startsWith("!");
                    String java = BedrockNames.entity(not ? value.substring(1) : value);
                    if (java != null) out.add("type=" + (not ? "!" : "") + java);
                    break;
                }
                case "family":
                case "hasitem":
                case "haspermission":
                case "has_property":
                case "scores":
                    break;
                default:
                    out.add(key + "=" + value);
            }
        }
        char javaKind = "sprae".indexOf(kind) >= 0 ? kind : 'e';
        return "@" + javaKind + (out.isEmpty() ? "" : "[" + String.join(",", out) + "]");
    }

    private static String gameMode(String mode) {
        switch (mode.toLowerCase(Locale.ROOT)) {
            case "1":
            case "c":
            case "creative":
                return "creative";
            case "2":
            case "a":
            case "adventure":
                return "adventure";
            case "3":
            case "6":
            case "sp":
            case "spectator":
                return "spectator";
            default:
                return "survival";
        }
    }

    private static String difficulty(String d) {
        switch (d.toLowerCase(Locale.ROOT)) {
            case "0":
            case "p":
            case "peaceful":
                return "peaceful";
            case "1":
            case "e":
            case "easy":
                return "easy";
            case "3":
            case "h":
            case "hard":
                return "hard";
            default:
                return "normal";
        }
    }

    // ---------------------------------------------------------------- commands answered here

    private static Result agent(EntityPlayerMP player, List<String> args) throws Exception {
        String sub = arg(args, 0, "").toLowerCase(Locale.ROOT);
        WorldServer world = (WorldServer) player.world;
        switch (sub) {
            case "create":
            case "tp": {
                Vec3d at = new Vec3d(Math.floor(player.posX) + 0.5, Math.floor(player.posY), Math.floor(player.posZ) + 0.5);
                EnumFacing facing = player.getHorizontalFacing();
                if (args.size() >= 4) {
                    BlockPos p = blockPos(player, args, 1);
                    at = new Vec3d(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    if (args.size() >= 5) facing = EnumFacing.fromAngle(Float.parseFloat(args.get(4)));
                }
                BlockPos p = new BlockPos(at);
                if (p.getY() < 0 || p.getY() >= world.getHeight() || !world.getWorldBorder().contains(p)) return Result.fail("Agent failed to teleport");
                return Agents.summon(player, world, at, facing) ? Result.ok(sub.equals("tp") ? "Agent teleported" : "Created Agent")
                    : Result.fail("Unable to create Agent");
            }
            case "getposition": {
                AgentEntity agent = AgentActions.agentFor(player);
                if (agent == null) return Result.fail("Cannot issue command, Agent is out of range");
                return Result.ok("Agent getposition successful").with("position", position(agent.blockPos()))
                    .with("y-rot", (double) MathHelper.wrapDegrees(agent.rotationYaw));
            }
            case "setitem": {
                // setitem slot item count [data]
                AgentEntity agent = AgentActions.agentFor(player);
                if (agent == null) return Result.fail("Cannot issue command, Agent is out of range");
                int slot = Integer.parseInt(arg(args, 1, "1")) - 1;
                int data = isInt(arg(args, 4, "")) ? Integer.parseInt(args.get(4)) : 0;
                BedrockNames.Ref item = BedrockNames.item(arg(args, 2, "air"), data);
                int count = Integer.parseInt(arg(args, 3, "1"));
                if (item == null || slot < 0 || slot >= AgentEntity.SLOTS) return Result.fail(INVALID_CALL, "Agent failed to set item");
                net.minecraft.item.Item it = net.minecraft.item.Item.getByNameOrId(item.id);
                if (it == null) return Result.fail(INVALID_CALL, "Agent failed to set item");
                ItemStack stack = new ItemStack(it, Math.max(0, count), item.aux);
                if (!item.nbt.isEmpty()) stack.setTagCompound(net.minecraft.nbt.JsonToNBT.getTagFromJson(item.nbt));
                if (stack.getCount() > stack.getMaxStackSize()) stack.setCount(stack.getMaxStackSize());
                agent.inventory().setInventorySlotContents(slot, stack);
                return Result.ok("Agent set item successful");
            }
            default:
                // the Agent's actions normally come as "action:agent" requests; answer them right away if not
                return AgentActions.runNow(player, args);
        }
    }

    private static Result testForBlock(EntityPlayerMP player, List<String> t) throws Exception {
        BlockPos pos = blockPos(player, t, 1);
        int data = isInt(arg(t, 5, "")) ? Integer.parseInt(t.get(5)) : -1;
        BedrockNames.Ref wanted = BedrockNames.block(arg(t, 4, "air"), Math.max(0, data));
        if (wanted == null) return Result.fail(INVALID_CALL, "Unknown block");
        IBlockState state = player.world.getBlockState(pos);
        boolean matches = String.valueOf(state.getBlock().getRegistryName()).equals(wanted.id)
            && (data < 0 || state.getBlock().getMetaFromState(state) == wanted.aux);
        String at = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        String message = matches ? "Successfully found the block at " + at + "."
            : "The block at " + at + " is " + BedrockNames.bedrock(state).id + " (expected: " + arg(t, 4, "air") + ").";
        return Result.ok(message).with("matches", matches).with("position", position(pos));
    }

    private static Result topSolidBlock(EntityPlayerMP player, List<String> t) throws Exception {
        BlockPos start = blockPos(player, t, 1);
        World world = player.world;
        int x = start.getX();
        int z = start.getZ();
        int y = Math.min(start.getY(), world.getHeight() - 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
        if (solid(world, p)) {
            while (p.getY() < world.getHeight() - 1 && solid(world, p.up())) p.setY(p.getY() + 1);
        } else {
            while (p.getY() > 0 && !solid(world, p)) p.setY(p.getY() - 1);
            if (!solid(world, p)) return Result.fail("No solid block below " + x + "," + y + "," + z);
        }
        return Result.ok("Top solid block found").with("position", position(p.toImmutable()));
    }

    private static boolean solid(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getCollisionBoundingBox(world, pos) != null && !state.getMaterial().isLiquid();
    }

    private static Result queryTarget(EntityPlayerMP player, List<String> t) throws Exception {
        String target = selector(player, arg(t, 1, "@s"));
        List<Entity> entities = CommandBase.getEntityList(player.getServer(), sender(player, null), target);
        JsonArray details = new JsonArray();
        for (Entity e : entities) {
            JsonObject o = new JsonObject();
            int dim = e.dimension;
            o.addProperty("dimension", dim == -1 ? 1 : dim == 1 ? 2 : 0);
            JsonObject pos = new JsonObject();
            pos.addProperty("x", e.posX);
            // Bedrock gives a player's position at eye level
            pos.addProperty("y", e instanceof EntityPlayer ? e.posY + e.getEyeHeight() : e.posY);
            pos.addProperty("z", e.posZ);
            o.add("position", pos);
            o.addProperty("uniqueId", e.getUniqueID().toString());
            o.addProperty("yRot", MathHelper.wrapDegrees(e.rotationYaw));
            details.add(o);
        }
        if (details.size() == 0) return Result.fail("No targets matched selector");
        return Result.ok("Target data").with("details", details.toString());
    }

    private static Result time(EntityPlayerMP player, List<String> t) {
        String sub = arg(t, 1, "");
        if (sub.equals("query")) {
            String what = arg(t, 2, "daytime");
            World world = player.world;
            long value;
            if (what.equals("gametime")) value = world.getTotalWorldTime() % Integer.MAX_VALUE;
            else if (what.equals("day")) value = world.getWorldTime() / 24000L % Integer.MAX_VALUE;
            else value = world.getWorldTime() % 24000L;
            String label = what.equals("gametime") ? "Gametime" : what.equals("day") ? "Day" : "Daytime";
            return Result.ok(label + " is " + value).with("value", (int) value);
        }
        String value = arg(t, 2, "0");
        if (value.equals("sunrise")) value = "23000";
        else if (value.equals("sunset")) value = "12000";
        return java(player, join("time", sub, value));
    }

    private static Result weather(EntityPlayerMP player, List<String> t) {
        String sub = arg(t, 1, "clear");
        if (sub.equals("query")) {
            World world = player.world;
            int w = world.isThundering() ? 2 : world.isRaining() ? 1 : 0;
            return Result.ok("Weather state is: " + new String[] {"clear", "rain", "thunder"}[w]).with("data", w);
        }
        return java(player, join("weather", sub, arg(t, 2, "")));
    }

    // ---------------------------------------------------------------- running a command

    /** what a MakeCode command runs as: the player (with operator commands for the host and World Builders), answers caught */
    static ICommandSender sender(EntityPlayerMP player, StringBuilder out) {
        boolean op = EduPermissions.isHost(player) || EduPermissions.isWorldBuilder(player);
        int[] stat = {0};
        return new ICommandSender() {
            @Override
            public String getName() {
                return player.getName();
            }

            @Override
            public ITextComponent getDisplayName() {
                return player.getDisplayName();
            }

            @Override
            public void sendMessage(ITextComponent message) {
                if (out == null) return;
                if (out.length() > 0) out.append('\n');
                out.append(message.getUnformattedText());
            }

            @Override
            public boolean canUseCommand(int permLevel, String commandName) {
                if (op && permLevel <= 2) return true;
                return player.canUseCommand(permLevel, commandName);
            }

            @Override
            public BlockPos getPosition() {
                return player.getPosition();
            }

            @Override
            public Vec3d getPositionVector() {
                return player.getPositionVector();
            }

            @Override
            public World getEntityWorld() {
                return player.world;
            }

            @Override
            public Entity getCommandSenderEntity() {
                return player;
            }

            @Override
            public boolean sendCommandFeedback() {
                return true;
            }

            @Override
            public void setCommandStat(CommandResultStats.Type type, int amount) {
                stat[0] = amount;
            }

            @Override
            public MinecraftServer getServer() {
                return player.getServer();
            }
        };
    }

    /** runs a 1.12 command as the player and turns the outcome into a Bedrock answer */
    static Result java(EntityPlayerMP player, String command) {
        if (command == null) return Result.fail(INVALID_CALL, "Unknown command");
        String first = command.split(" ")[0];
        if ((first.equals("wb") || first.equals("worldbuilder")) && !EduPermissions.isHost(player)) {
            return Result.fail("Only the world's host can use that command");
        }
        StringBuilder out = new StringBuilder();
        int done = player.getServer().getCommandManager().executeCommand(sender(player, out), command);
        String message = out.length() == 0 ? (done > 0 ? "Done" : "Command failed") : out.toString();
        Result r = done > 0 ? Result.ok(message) : Result.fail(message);
        return r.with("value", done);
    }

    // ---------------------------------------------------------------- helpers

    static String playerName(EntityPlayerMP player) {
        return player.getGameProfile().getName();
    }

    static JsonObject position(BlockPos pos) {
        JsonObject o = new JsonObject();
        o.addProperty("x", pos.getX());
        o.addProperty("y", pos.getY());
        o.addProperty("z", pos.getZ());
        return o;
    }

    private static BlockPos blockPos(EntityPlayerMP player, List<String> t, int from) throws Exception {
        String[] coords = {arg(t, from, "~"), arg(t, from + 1, "~"), arg(t, from + 2, "~")};
        return CommandBase.parseBlockPos(player, coords, 0, false);
    }

    /** splits a command line at spaces, keeping [...], {...} and "..." together */
    static List<String> tokens(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int depth = 0;
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && (i == 0 || line.charAt(i - 1) != '\\')) quoted = !quoted;
            else if (!quoted && (c == '[' || c == '{')) depth++;
            else if (!quoted && (c == ']' || c == '}')) depth = Math.max(0, depth - 1);
            if (c == ' ' && !quoted && depth == 0) {
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** the text of the line after its first {@code n} tokens (for messages, which keep their spacing) */
    static String rest(String line, int n) {
        List<String> t = tokens(line);
        if (n >= t.size()) return "";
        int pos = 0;
        for (int i = 0; i < n; i++) pos = line.indexOf(t.get(i), pos) + t.get(i).length();
        return line.substring(pos).trim();
    }

    private static List<String> splitTop(String s, char sep) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{' || c == '[') depth++;
            else if (c == '}' || c == ']') depth--;
            else if (c == sep && depth == 0) {
                out.add(s.substring(start, i));
                start = i + 1;
            }
        }
        if (start < s.length()) out.add(s.substring(start));
        return out;
    }

    static String arg(List<String> t, int i, String fallback) {
        return i < t.size() ? t.get(i) : fallback;
    }

    static boolean isInt(String s) {
        return s.matches("-?\\d+");
    }

    private static boolean isCoordinate(String s) {
        return s.matches("[~^]?-?\\d*\\.?\\d*");
    }

    private static String bool(String s) {
        return s.equalsIgnoreCase("false") || s.equals("0") ? "false" : "true";
    }

    /** a JSON string, which 1.12's text arguments accept as plain text */
    static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(p);
        }
        return sb.toString();
    }

    private BedrockCommands() {
    }
}
