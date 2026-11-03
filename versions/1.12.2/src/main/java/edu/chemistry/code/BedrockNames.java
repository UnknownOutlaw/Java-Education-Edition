package edu.chemistry.code;

import edu.chemistry.EduMod;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Bedrock block, item and mob names (as MakeCode sends them, with Bedrock's data values) to Minecraft 1.12's, and back.
 * Bedrock's older names and data values are Minecraft 1.12's own, so most need nothing doing; the newer one-name-per-
 * block names Bedrock uses now are looked up in the game's flattening table (read backwards), and Education's own
 * blocks and items are this mod's.
 */
public final class BedrockNames {
    /** a block or item as one game names it: its id and data value (and, for items, any NBT) */
    public static final class Ref {
        public final String id;
        public final int aux;
        public final String nbt;

        public Ref(String id, int aux) {
            this(id, aux, "");
        }

        public Ref(String id, int aux, String nbt) {
            this.id = id;
            this.aux = aux;
            this.nbt = nbt;
        }

        /** "minecraft:wool 14" for a command */
        public String command() {
            return this.id + " " + this.aux;
        }
    }

    /** Bedrock's colour data values for wool, stained glass... (white first) */
    static final String[] WOOL_COLORS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    /** Bedrock's colour data values for dyes and the dyed Education items (black first) */
    static final String[] DYE_COLORS = {"black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray",
        "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
    /** Education's compound data values, in Bedrock's order */
    static final String[] COMPOUNDS = {"salt", "sodium_oxide", "lye", "magnesium_nitrate", "iron_sulfide", "lithium_hydride",
        "sodium_hydride", "calcium_bromide", "magnesium_oxide", "sodium_acetate", "luminol", "aluminum_oxide", "boron_trioxide",
        "soap", "polyethylene", "garbage", "magnesium_salts", "sulfate", "barium_sulfate", "potassium_chloride",
        "mercuric_chloride", "cerium_chloride", "tungsten_chloride", "calcium_chloride", "water", "glue", "hypochlorite",
        "crude_oil", "latex", "potassium_iodide", "sodium_fluoride", "benzene", "hydrogen_peroxide", "ammonia",
        "sodium_hypochlorite"};
    private static final String[] MEDICINES = {"edu:eye_drops", "edu:tonic", "edu:antidote", "edu:elixir"};
    private static final String[] SPARKLER_COLORS = {"orange", "blue", "red", "purple", "green"};

    /** Bedrock names that aren't 1.12's: Bedrock -> 1.12 (id and data value) */
    private static final Map<String, Ref> ALIASES = new HashMap<>();
    /** today's names (as Bedrock and Java use them now) -> 1.12, from the flattening table */
    private static Map<String, Ref> flat;
    private static final Map<String, String> MOBS = new HashMap<>();
    private static final Map<String, String> MOBS_REVERSE = new HashMap<>();
    /** 1.12 id (and data value) -> Bedrock, where they differ */
    private static final Map<String, Ref> REVERSE = new HashMap<>();

    private static void alias(String bedrock, String id, int aux) {
        ALIASES.put(bedrock, new Ref(id.indexOf(':') < 0 ? "minecraft:" + id : id, aux));
    }

    private static void mob(String bedrock, String java) {
        MOBS.put(bedrock, java);
        MOBS_REVERSE.putIfAbsent(java, bedrock);
    }

    static {
        alias("chemical_heat", "edu:heat_block", 0);
        alias("rapid_fertilizer", "edu:super_fertilizer", 0);
        alias("chalkboard", "edu:slate", 0);
        alias("invisibleBedrock", "barrier", 0);
        alias("invisiblebedrock", "barrier", 0);
        alias("glowingobsidian", "obsidian", 0);
        alias("stone_block_slab", "stone_slab", 0);
        alias("double_stone_block_slab", "double_stone_slab", 0);
        alias("stone_block_slab2", "stone_slab2", 0);
        alias("concretePowder", "concrete_powder", 0);
        alias("concretepowder", "concrete_powder", 0);
        alias("seaLantern", "sea_lantern", 0);
        alias("frame", "item_frame", 0);
        alias("fireworksCharge", "firework_charge", 0);
        alias("appleEnchanted", "golden_apple", 1);
        alias("muttonRaw", "mutton", 0);
        alias("muttonCooked", "cooked_mutton", 0);
        alias("turtle_shell_piece", "air", 0);
        alias("lodestonecompass", "compass", 0);
        alias("empty_map", "map", 0);
        alias("netherbrick", "netherbrick", 0);
        alias("fence", "fence", 0);
        alias("lit_furnace", "lit_furnace", 0);

        mob("snow_golem", "snowman");
        mob("iron_golem", "villager_golem");
        mob("evocation_fang", "evocation_fangs");
        mob("splash_potion", "potion");
        mob("lingering_potion", "potion");
        mob("npc", "edu:npc");
        mob("agent", "edu:agent");
        mob("ender_crystal", "ender_crystal");
        mob("thrown_trident", "arrow");

        REVERSE.put("edu:heat_block@0", new Ref("chemical_heat", 0));
        REVERSE.put("edu:super_fertilizer@0", new Ref("rapid_fertilizer", 0));
        REVERSE.put("minecraft:stone_slab", new Ref("stone_block_slab", -1));
        REVERSE.put("minecraft:stone_slab2", new Ref("stone_block_slab2", -1));
        REVERSE.put("minecraft:concrete_powder", new Ref("concretePowder", -1));
        REVERSE.put("minecraft:sea_lantern", new Ref("seaLantern", -1));
        REVERSE.put("minecraft:barrier", new Ref("invisibleBedrock", -1));
    }

    /** today's names -> 1.12 (written into the mod by its build, from Minecraft's flattening tables) */
    private static Map<String, Ref> flat() {
        if (flat != null) return flat;
        Map<String, Ref> m = new HashMap<>();
        try (InputStream in = BedrockNames.class.getResourceAsStream("/assets/edu/codebuilder/names_1122.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) {
                    String[] p = line.trim().split(" ");
                    if (p.length == 3) m.put(p[0], new Ref("minecraft:" + p[1], Integer.parseInt(p[2])));
                }
            }
        } catch (Exception e) {
            EduMod.LOG.warn("Couldn't read the Code Builder block names", e);
        }
        flat = m;
        return m;
    }

    private static boolean isBlock(String id) {
        return Block.REGISTRY.containsKey(new ResourceLocation(id));
    }

    private static boolean isItem(String id) {
        return Item.REGISTRY.containsKey(new ResourceLocation(id));
    }

    /** Education's own blocks and items with data values, or null */
    private static Ref education(String name, int data) {
        int i = Math.max(0, data);
        switch (name) {
            case "compound":
                return new Ref("edu:" + COMPOUNDS[Math.min(i, COMPOUNDS.length - 1)], 0);
            case "medicine":
                return new Ref(MEDICINES[Math.min(i, MEDICINES.length - 1)], 0);
            case "board":
                return new Ref(new String[] {"edu:slate", "edu:poster", "edu:board"}[Math.min(i, 2)], 0);
            case "hard_stained_glass":
                return new Ref("edu:hard_" + WOOL_COLORS[i & 15] + "_stained_glass", 0);
            case "hard_stained_glass_pane":
                return new Ref("edu:hard_" + WOOL_COLORS[i & 15] + "_stained_glass_pane", 0);
            case "hard_glass":
                return new Ref("edu:hard_glass", 0);
            case "hard_glass_pane":
                return new Ref("edu:hard_glass_pane", 0);
            case "glow_stick":
                return new Ref("edu:glow_stick_" + DYE_COLORS[i & 15], 0);
            case "balloon":
                return new Ref("edu:balloon_" + DYE_COLORS[i & 15], 0);
            case "colored_torch_rg":
                return new Ref(data >= 8 ? "edu:colored_torch_green" : "edu:colored_torch_red", 0);
            case "colored_torch_bp":
                return new Ref(data >= 8 ? "edu:colored_torch_purple" : "edu:colored_torch_blue", 0);
            case "chemistry_table": {
                String[] tables = {"edu:compound_creator", "edu:material_reducer", "edu:element_constructor", "edu:lab_table"};
                return new Ref(tables[Math.min(3, i >> 2)], 0);
            }
            case "underwater_torch":
                return new Ref("edu:underwater_torch", 0);
            default:
                break;
        }
        if (name.equals("tnt") && i >= 2) return new Ref("edu:underwater_tnt", 0);
        if (name.startsWith("sparkler")) {
            String color = i < DYE_COLORS.length ? DYE_COLORS[i] : "orange";
            for (String c : SPARKLER_COLORS) if (c.equals(color)) return new Ref("edu:sparkler_" + c, 0);
            return new Ref("edu:sparkler_orange", 0);
        }
        if (name.startsWith("element_")) return new Ref("edu:" + name, 0);
        return null;
    }

    /** what a Bedrock name and data value means here, whether or not it's a block or item */
    private static Ref resolve(String bedrock, int data) {
        String name = bedrock.startsWith("minecraft:") ? bedrock.substring(10) : bedrock;
        if (name.startsWith("edu:")) return new Ref(name, Math.max(0, data));
        Ref edu = education(name, data);
        if (edu != null) return edu;
        Ref alias = ALIASES.get(name);
        if (alias != null) return new Ref(alias.id, alias.aux != 0 ? alias.aux : Math.max(0, data));
        String id = "minecraft:" + name;
        if (isBlock(id) || isItem(id)) return new Ref(id, Math.max(0, data));
        Ref f = flat().get(name);
        if (f != null) return f;
        if (isBlock("edu:" + name) || isItem("edu:" + name)) return new Ref("edu:" + name, 0);
        return null;
    }

    /** the 1.12 block (id and data value) for a Bedrock block name and data value, or null */
    public static Ref block(String bedrock, int data) {
        Ref r = resolve(bedrock, data);
        return r != null && isBlock(r.id) ? r : null;
    }

    /** the 1.12 item (id, data value, NBT) for a Bedrock item or block name and data value, or null */
    public static Ref item(String bedrock, int data) {
        String name = bedrock.startsWith("minecraft:") ? bedrock.substring(10) : bedrock;
        if (name.equals("spawn_egg") && data > 0) {
            String mob = MakeCodeIds.mobName(data);
            String java = mob != null ? entity(mob) : null;
            if (java == null) return null;
            if (java.equals("edu:npc")) return new Ref("edu:npc_spawn_egg", 0);
            if (java.equals("edu:agent")) return new Ref("edu:agent_spawn_egg", 0);
            return new Ref("minecraft:spawn_egg", 0, "{EntityTag:{id:\"" + java + "\"}}");
        }
        if (name.endsWith("_spawn_egg")) {
            String java = entity(name.substring(0, name.length() - 10));
            if (java != null && !java.startsWith("edu:")) return new Ref("minecraft:spawn_egg", 0, "{EntityTag:{id:\"" + java + "\"}}");
        }
        Ref r = resolve(bedrock, data);
        if (r == null) return null;
        if (isItem(r.id)) return r;
        // blocks whose item is called something else
        Block b = Block.REGISTRY.getObject(new ResourceLocation(r.id));
        Item item = Item.getItemFromBlock(b);
        if (item != net.minecraft.init.Items.AIR) return new Ref(String.valueOf(item.getRegistryName()), r.aux);
        return null;
    }

    /** the 1.12 entity id for a Bedrock mob name, or null */
    public static String entity(String bedrock) {
        String name = bedrock.startsWith("minecraft:") ? bedrock.substring(10) : bedrock;
        String mapped = MOBS.get(name);
        for (String id : mapped != null ? new String[] {mapped} : new String[] {"minecraft:" + name, "edu:" + name}) {
            ResourceLocation key = new ResourceLocation(id);
            if (EntityList.isRegistered(key) || "minecraft:lightning_bolt".equals(id)) return key.toString();
        }
        return null;
    }

    private static Ref bedrockName(ResourceLocation key, int meta) {
        if (key == null) return new Ref("air", 0);
        Ref special = REVERSE.get(key + "@" + meta);
        if (special == null) special = REVERSE.get(key.toString());
        if (special != null) return new Ref(special.id, special.aux < 0 ? meta : special.aux);
        // Education's own blocks and items have the same names, without the namespace
        return new Ref(key.getPath(), meta);
    }

    /** the Bedrock name and data value of a block, as MakeCode knows it */
    public static Ref bedrock(IBlockState state) {
        return bedrockName(state.getBlock().getRegistryName(), state.getBlock().getMetaFromState(state));
    }

    /** the Bedrock name and data value of an item */
    public static Ref bedrock(ItemStack stack) {
        return bedrockName(stack.getItem().getRegistryName(), stack.getItem().getHasSubtypes() ? stack.getMetadata() : 0);
    }

    /** the Bedrock name of a mob */
    public static String bedrock(Entity entity) {
        ResourceLocation key = EntityList.getKey(entity);
        if (key == null) return "unknown";
        String mapped = MOBS_REVERSE.get(key.getNamespace().equals("minecraft") ? key.getPath() : key.toString());
        if (mapped == null) mapped = MOBS_REVERSE.get(key.toString());
        return mapped != null ? mapped : key.getPath();
    }

    private BedrockNames() {
    }
}
