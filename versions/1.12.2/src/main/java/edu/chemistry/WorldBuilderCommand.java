package edu.chemistry;

import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * Education's /wb (also /worldbuilder): gives or takes World Builder.
 * /wb toggles it for yourself, /wb &lt;players&gt; toggles it for them, /wb &lt;players&gt; true|false sets it.
 * Players: only the world's host (the player who owns the singleplayer / LAN world), or owner-level operators on a
 * dedicated server. It also works in command blocks and the server console.
 */
public class WorldBuilderCommand extends CommandBase {
    private final String name;

    public WorldBuilderCommand(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.edu.wb.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        EntityPlayerMP player = EduPermissions.typedBy(sender);
        if (player != null) return EduPermissions.isHost(player);
        return sender.canUseCommand(2, this.getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        List<EntityPlayerMP> players = args.length == 0 ? Collections.singletonList(getCommandSenderAsPlayer(sender))
            : getPlayers(server, sender, args[0]);
        Boolean value = null;
        if (args.length >= 2) {
            if (!args[1].equals("true") && !args[1].equals("false")) throw new WrongUsageException(this.getUsage(sender));
            value = Boolean.parseBoolean(args[1]);
        }
        for (EntityPlayerMP player : players) {
            boolean on = value != null ? value : !player.getTags().contains(EduPermissions.WORLD_BUILDER_TAG);
            if (on) player.addTag(EduPermissions.WORLD_BUILDER_TAG);
            else player.removeTag(EduPermissions.WORLD_BUILDER_TAG);
            EduEvents.sync(player);
            notifyCommandListener(sender, this, on ? "commands.edu.wb.on" : "commands.edu.wb.off", player.getDisplayName());
            if (sender != player) player.sendMessage(new TextComponentTranslation(on ? "commands.edu.wb.you_on" : "commands.edu.wb.you_off"));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
        if (args.length == 2) return getListOfStringsMatchingLastWord(args, "true", "false");
        return Collections.emptyList();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 0;
    }
}
