package edu.chemistry;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Bedrock's "Education Edition" world toggle, as a game rule ({@code edu:education_features}). It is off by default,
 * like Bedrock; the world creation screen has a button for it and it can be changed later with /gamerule. Minecraft
 * 1.12's game rules are strings kept in each world's level.dat, so the mod adds its two when a world loads.
 */
public final class EduRules {
    public static final String EDUCATION_FEATURES = "edu:education_features";
    /** Bedrock's "Immutable World": only World Builders can build, except above Allow blocks */
    public static final String IMMUTABLE_WORLD = "edu:immutable_world";

    /** the rule's value in the world this client is connected to (sent by the server, used to show or hide the creative tab) */
    public static volatile boolean clientEnabled = false;
    public static volatile boolean clientImmutable = false;
    /** run (on the client thread) whenever {@link #clientEnabled} changes; recipe viewers use it to show or hide the items */
    public static Runnable onClientEnabledChanged = () -> {
    };
    /** the value a world being created on this computer should start with (the world creation screen's button) */
    public static volatile boolean newWorldValue = false;

    /** adds the two rules to a world that doesn't have them yet (a world from before the mod, or a new one) */
    public static void addTo(GameRules rules, boolean newWorld) {
        if (!rules.hasRule(EDUCATION_FEATURES)) {
            rules.addGameRule(EDUCATION_FEATURES, Boolean.toString(newWorld && newWorldValue), GameRules.ValueType.BOOLEAN_VALUE);
        }
        if (!rules.hasRule(IMMUTABLE_WORLD)) {
            rules.addGameRule(IMMUTABLE_WORLD, "false", GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    private static boolean rule(World world, String name) {
        GameRules rules = world.getGameRules();
        return rules.hasRule(name) && rules.getBoolean(name);
    }

    /** Server worlds read the rule; anything else (client prediction) is allowed and the server decides. */
    public static boolean enabled(World world) {
        return !(world instanceof WorldServer) || rule(world, EDUCATION_FEATURES);
    }

    /** the rule's value on whichever side this is (the client uses what the server sent) */
    public static boolean on(World world) {
        return world.isRemote ? clientEnabled : rule(world, EDUCATION_FEATURES);
    }

    public static boolean immutable(World world) {
        return world.isRemote ? clientImmutable : rule(world, IMMUTABLE_WORLD);
    }

    public static boolean isEdu(Item item) {
        ResourceLocation id = item.getRegistryName();
        return id != null && EduMod.MOD_ID.equals(id.getNamespace());
    }

    public static boolean isEdu(ItemStack stack) {
        return !stack.isEmpty() && isEdu(stack.getItem());
    }

    public static boolean isEdu(Block block) {
        ResourceLocation id = block.getRegistryName();
        return id != null && EduMod.MOD_ID.equals(id.getNamespace());
    }

    public static void tellDisabled(EntityPlayerMP player) {
        TextComponentTranslation text = new TextComponentTranslation("message.edu.disabled");
        text.getStyle().setColor(TextFormatting.RED);
        player.sendStatusMessage(text, true);
    }

    private EduRules() {
    }
}
