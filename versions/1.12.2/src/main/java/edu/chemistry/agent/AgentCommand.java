package edu.chemistry.agent;

import edu.chemistry.EduRules;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;

/**
 * Education's /agent command: tells your Agent what to do, one step at a time. Anyone can use it on their own Agent
 * (World Builder isn't needed); it works for players, and from command blocks through /execute. The first /agent
 * command a player uses makes their Agent next to them.
 * <ul>
 * <li>create, tp [x y z] [y-rot]: bring the Agent (making it if needed)</li>
 * <li>move, turn, attack, destroy, place, till, collect, drop, dropall, transfer: do something</li>
 * <li>detect, detectredstone, inspect, inspectdata, getitemcount, getitemspace, getitemdetail, getposition: find
 * something out (the answer is also the command's result, for /stats)</li>
 * <li>setitem: put items in the Agent's inventory (operators only, like give)</li>
 * </ul>
 * Directions are forward, back, left, right, up and down, from where the Agent faces. Slots are 1 to 27.
 */
public class AgentCommand extends CommandBase {
    private static final List<String> SUBS = Arrays.asList("create", "tp", "move", "turn", "attack", "destroy", "till", "place",
        "collect", "drop", "dropall", "transfer", "detect", "detectredstone", "inspect", "inspectdata", "getitemcount",
        "getitemspace", "getitemdetail", "getposition", "setitem", "interact");
    private static final String[] DIRECTIONS = {"forward", "back", "left", "right", "up", "down"};

    @Override
    public String getName() {
        return "agent";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.edu.agent.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    private static AgentDirection direction(String[] args, int i, ICommandSender sender) throws CommandException {
        if (i < args.length) {
            for (AgentDirection d : AgentDirection.values()) if (d.word.equals(args[i].toLowerCase(Locale.ROOT))) return d;
        }
        throw new WrongUsageException("commands.edu.agent.usage");
    }

    private static int slot(String[] args, int i) throws CommandException {
        if (i >= args.length) throw new WrongUsageException("commands.edu.agent.usage");
        return parseInt(args[i], 1, AgentEntity.SLOTS) - 1;
    }

    /** the player's Agent, made beside them the first time */
    private static AgentEntity agentFor(EntityPlayerMP player) throws CommandException {
        if (!EduRules.enabled(player.world)) throw new CommandException("message.edu.disabled");
        Agents.Lookup found = Agents.lookup(player);
        if (found.agent != null) return found.agent;
        if (found.loading) throw new CommandException("commands.agent.outofrange");
        if (!Agents.summon(player, (WorldServer) player.world, new Vec3d(Math.floor(player.posX) + 0.5, Math.floor(player.posY),
            Math.floor(player.posZ) + 0.5), player.getHorizontalFacing())) {
            throw new CommandException("commands.agent.createagent.failed");
        }
        AgentEntity agent = Agents.find(player);
        if (agent == null) throw new CommandException("commands.agent.createagent.failed");
        return agent;
    }

    private static void done(ICommandSender sender, String name, boolean ok, AgentEntity agent) throws CommandException {
        if (!ok) {
            agent.shrug();
            throw new CommandException("commands.agent." + name + ".failed");
        }
        sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, 1);
        if (sender.sendCommandFeedback()) sender.sendMessage(new TextComponentTranslation("commands.agent." + name + ".success"));
    }

    private static void answer(ICommandSender sender, String name, String text, int value) {
        sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, value);
        sender.sendMessage(new TextComponentTranslation("commands.edu.agent.result", new TextComponentTranslation("commands.agent." + name + ".success"), text));
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(this.getUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create":
            case "tp": {
                if (!EduRules.enabled(player.world)) throw new CommandException("message.edu.disabled");
                String name = sub.equals("tp") ? "tpagent" : "createagent";
                BlockPos pos = args.length >= 4 ? parseBlockPos(sender, args, 1, false) : player.getPosition();
                EnumFacing facing = args.length >= 5 ? EnumFacing.fromAngle(parseDouble(args[4])) : player.getHorizontalFacing();
                WorldServer world = (WorldServer) player.world;
                boolean ok = pos.getY() >= 0 && pos.getY() < world.getHeight() && world.getWorldBorder().contains(pos)
                    && Agents.summon(player, world, new Vec3d(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), facing);
                if (!ok) {
                    AgentEntity agent = Agents.find(player);
                    if (agent != null) agent.shrug();
                    throw new CommandException("commands.agent." + name + ".failed");
                }
                sender.sendMessage(new TextComponentTranslation("commands.agent." + name + ".success"));
                return;
            }
            default:
                break;
        }
        AgentEntity agent = agentFor(player);
        switch (sub) {
            case "move":
                done(sender, "move", agent.move(direction(args, 1, sender)), agent);
                break;
            case "turn": {
                String way = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
                if (!way.equals("left") && !way.equals("right")) throw new WrongUsageException(this.getUsage(sender));
                agent.turn(way.equals("right"));
                done(sender, "turn", true, agent);
                break;
            }
            case "attack":
                done(sender, "attack", agent.attack(direction(args, 1, sender)), agent);
                break;
            case "destroy":
                done(sender, "destroy", agent.destroy(direction(args, 1, sender)), agent);
                break;
            case "till":
                done(sender, "till", agent.till(direction(args, 1, sender)), agent);
                break;
            case "interact":
                done(sender, "interact", agent.interactWith(direction(args, 1, sender)), agent);
                break;
            case "place":
                done(sender, "place", agent.place(slot(args, 1), direction(args, 2, sender)), agent);
                break;
            case "collect": {
                Item only = null;
                if (args.length > 1 && !args[1].equalsIgnoreCase("all")) only = getItemByText(sender, args[1]);
                done(sender, "collect", agent.collect(only), agent);
                break;
            }
            case "drop":
                if (args.length < 4) throw new WrongUsageException(this.getUsage(sender));
                done(sender, "drop", agent.drop(slot(args, 1), parseInt(args[2], 1, 64), direction(args, 3, sender)), agent);
                break;
            case "dropall":
                done(sender, "dropall", agent.dropAll(direction(args, 1, sender)), agent);
                break;
            case "transfer":
                if (args.length < 4) throw new WrongUsageException(this.getUsage(sender));
                done(sender, "transfer", agent.transfer(slot(args, 1), parseInt(args[2], 1, 64), slot(args, 3)), agent);
                break;
            case "detect": {
                boolean yes = agent.detect(direction(args, 1, sender));
                answer(sender, "detect", Boolean.toString(yes), yes ? 1 : 0);
                break;
            }
            case "detectredstone": {
                boolean yes = agent.detectRedstone(direction(args, 1, sender));
                answer(sender, "detectredstone", Boolean.toString(yes), yes ? 1 : 0);
                break;
            }
            case "inspect":
                answer(sender, "inspect", agent.inspect(direction(args, 1, sender)), 1);
                break;
            case "inspectdata":
                answer(sender, "inspectdata", agent.inspectData(direction(args, 1, sender)), 1);
                break;
            case "getitemcount": {
                int n = agent.inventory().getStackInSlot(slot(args, 1)).getCount();
                answer(sender, "getitemcount", Integer.toString(n), n);
                break;
            }
            case "getitemspace": {
                ItemStack stack = agent.inventory().getStackInSlot(slot(args, 1));
                int n = stack.isEmpty() ? 64 : stack.getMaxStackSize() - stack.getCount();
                answer(sender, "getitemspace", Integer.toString(n), n);
                break;
            }
            case "getitemdetail": {
                ItemStack stack = agent.inventory().getStackInSlot(slot(args, 1));
                String id = AgentEntity.shortId(String.valueOf(stack.getItem().getRegistryName()));
                answer(sender, "getitemdetail", stack.isEmpty() ? "air" : stack.getCount() + " " + id, stack.isEmpty() ? 0 : 1);
                break;
            }
            case "getposition": {
                BlockPos pos = agent.blockPos();
                answer(sender, "getposition", pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), 1);
                break;
            }
            case "setitem": {
                // like /give, making items is for operators
                if (!sender.canUseCommand(2, "give")) throw new CommandException("commands.generic.permission");
                if (args.length < 4) throw new WrongUsageException(this.getUsage(sender));
                int slot = slot(args, 1);
                Item item = getItemByText(sender, args[2]);
                int count = parseInt(args[3], 0, 64);
                int data = args.length > 4 ? parseInt(args[4], 0) : 0;
                agent.inventory().setInventorySlotContents(slot, count == 0 ? ItemStack.EMPTY : new ItemStack(item, count, data));
                done(sender, "setitem", true, agent);
                break;
            }
            default:
                throw new WrongUsageException(this.getUsage(sender));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, SUBS);
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && sub.equals("turn")) return getListOfStringsMatchingLastWord(args, "left", "right");
        if (args.length == 2 && sub.equals("collect")) return getListOfStringsMatchingLastWord(args, Item.REGISTRY.getKeys());
        if (args.length == 2 && Arrays.asList("move", "attack", "destroy", "till", "dropall", "detect", "detectredstone", "inspect",
            "inspectdata", "interact").contains(sub)) return getListOfStringsMatchingLastWord(args, DIRECTIONS);
        if (args.length == 3 && sub.equals("place")) return getListOfStringsMatchingLastWord(args, DIRECTIONS);
        if (args.length == 4 && sub.equals("drop")) return getListOfStringsMatchingLastWord(args, DIRECTIONS);
        if (args.length == 3 && sub.equals("setitem")) return getListOfStringsMatchingLastWord(args, Item.REGISTRY.getKeys());
        if (sub.equals("tp") && args.length >= 2 && args.length <= 4) return getTabCompletionCoordinate(args, 1, pos);
        return Collections.emptyList();
    }
}
