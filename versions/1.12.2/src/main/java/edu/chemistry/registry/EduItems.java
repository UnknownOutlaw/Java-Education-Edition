package edu.chemistry.registry;

import edu.chemistry.EduMod;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.data.ChemData;
import edu.chemistry.item.AgentSpawnEggItem;
import edu.chemistry.item.BalloonItem;
import edu.chemistry.item.CameraItem;
import edu.chemistry.item.ChalkboardItem;
import edu.chemistry.item.CompoundItem;
import edu.chemistry.item.ElementBlockItem;
import edu.chemistry.item.GlowStickItem;
import edu.chemistry.item.IceBombItem;
import edu.chemistry.item.MedicineItem;
import edu.chemistry.item.NpcSpawnEggItem;
import edu.chemistry.item.PhotoItem;
import edu.chemistry.item.SimpleUseItem;
import edu.chemistry.item.SparklerItem;
import edu.chemistry.item.SuperFertilizerItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;

public final class EduItems {
    public static final Item[] ELEMENTS = new Item[119];
    public static final Map<String, Item> COMPOUNDS = new LinkedHashMap<>();

    public static Item ELEMENT_CONSTRUCTOR;
    public static Item COMPOUND_CREATOR;
    public static Item LAB_TABLE;
    public static Item MATERIAL_REDUCER;
    public static Item HEAT_BLOCK;
    public static Item UNDERWATER_TNT;
    public static Item UNDERWATER_TORCH;
    public static Item HARD_GLASS;
    public static Item SLATE;
    public static Item NPC_SPAWN_EGG;
    public static Item AGENT_SPAWN_EGG;
    public static Item CAMERA;
    public static Item PORTFOLIO;
    public static Item PHOTO;
    public static Item ALLOW;
    public static Item DENY;
    public static Item BORDER;
    public static Item POSTER;
    public static Item BOARD;
    public static Item HARD_GLASS_PANE;
    public static final Map<EnumDyeColor, Item> HARD_STAINED_GLASS = new EnumMap<>(EnumDyeColor.class);
    public static final Map<EnumDyeColor, Item> HARD_STAINED_GLASS_PANE = new EnumMap<>(EnumDyeColor.class);
    public static final Map<String, Item> COLORED_TORCHES = new LinkedHashMap<>();

    public static Item BLEACH;
    public static Item ICE_BOMB;
    public static Item SUPER_FERTILIZER;
    public static Item ANTIDOTE;
    public static Item ELIXIR;
    public static Item EYE_DROPS;
    public static Item TONIC;
    public static Item GUIDE_BOOK;
    public static final Map<String, Item> SPARKLERS = new LinkedHashMap<>();
    public static final Map<EnumDyeColor, Item> GLOW_STICKS = new EnumMap<>(EnumDyeColor.class);
    public static final Map<EnumDyeColor, Item> BALLOONS = new EnumMap<>(EnumDyeColor.class);

    public static final List<String> SPARKLER_COLORS = Arrays.asList("orange", "blue", "red", "purple", "green");
    /** glow sticks exist in every dye colour except light gray and black */
    public static final List<EnumDyeColor> GLOW_STICK_COLORS = Arrays.asList(EnumDyeColor.WHITE, EnumDyeColor.ORANGE, EnumDyeColor.MAGENTA,
        EnumDyeColor.LIGHT_BLUE, EnumDyeColor.YELLOW, EnumDyeColor.LIME, EnumDyeColor.PINK, EnumDyeColor.GRAY, EnumDyeColor.CYAN,
        EnumDyeColor.PURPLE, EnumDyeColor.BLUE, EnumDyeColor.BROWN, EnumDyeColor.GREEN, EnumDyeColor.RED);

    static final List<Item> ALL = new ArrayList<>();

    static Item register(String name, Item item) {
        item.setRegistryName(EduMod.id(name));
        item.setTranslationKey(EduMod.MOD_ID + "." + name);
        ALL.add(item);
        return item;
    }

    static Item block(Block block) {
        return block(block, new ItemBlock(block));
    }

    static Item block(Block block, Item item) {
        return register(block.getRegistryName().getPath(), item);
    }

    static void init() {
        if (!ALL.isEmpty()) return;
        for (int z = 0; z <= 118; z++) {
            ELEMENTS[z] = block(EduBlocks.ELEMENTS[z], new ElementBlockItem(EduBlocks.ELEMENTS[z], z));
        }

        ELEMENT_CONSTRUCTOR = block(EduBlocks.ELEMENT_CONSTRUCTOR);
        COMPOUND_CREATOR = block(EduBlocks.COMPOUND_CREATOR);
        LAB_TABLE = block(EduBlocks.LAB_TABLE);
        MATERIAL_REDUCER = block(EduBlocks.MATERIAL_REDUCER);
        HEAT_BLOCK = block(EduBlocks.HEAT_BLOCK);
        UNDERWATER_TNT = block(EduBlocks.UNDERWATER_TNT);
        UNDERWATER_TORCH = block(EduBlocks.UNDERWATER_TORCH);
        for (Map.Entry<String, Block> e : EduBlocks.COLORED_TORCHES.entrySet()) COLORED_TORCHES.put(e.getKey(), block(e.getValue()));
        HARD_GLASS = block(EduBlocks.HARD_GLASS);
        ALLOW = block(EduBlocks.ALLOW);
        DENY = block(EduBlocks.DENY);
        BORDER = block(EduBlocks.BORDER);
        CAMERA = register("camera", new CameraItem());
        PORTFOLIO = register("portfolio", new SimpleUseItem(false));
        GUIDE_BOOK = register("guide_book", new SimpleUseItem(true));
        PHOTO = register("photo", new PhotoItem());
        NPC_SPAWN_EGG = register("npc_spawn_egg", new NpcSpawnEggItem());
        AGENT_SPAWN_EGG = register("agent_spawn_egg", new AgentSpawnEggItem());
        SLATE = block(EduBlocks.SLATE, new ChalkboardItem((ChalkboardBlock) EduBlocks.SLATE));
        POSTER = block(EduBlocks.POSTER, new ChalkboardItem((ChalkboardBlock) EduBlocks.POSTER));
        BOARD = block(EduBlocks.BOARD, new ChalkboardItem((ChalkboardBlock) EduBlocks.BOARD));
        for (EnumDyeColor c : EnumDyeColor.values()) HARD_STAINED_GLASS.put(c, block(EduBlocks.HARD_STAINED_GLASS.get(c)));
        HARD_GLASS_PANE = block(EduBlocks.HARD_GLASS_PANE);
        for (EnumDyeColor c : EnumDyeColor.values()) HARD_STAINED_GLASS_PANE.put(c, block(EduBlocks.HARD_STAINED_GLASS_PANE.get(c)));

        for (int i = 0; i < ChemData.COMPOUND_IDS.length; i++) {
            String id = ChemData.COMPOUND_IDS[i];
            COMPOUNDS.put(id, register(id, new CompoundItem(i)));
        }

        BLEACH = register("bleach", new Item());
        ICE_BOMB = register("ice_bomb", new IceBombItem());
        SUPER_FERTILIZER = register("super_fertilizer", new SuperFertilizerItem());
        ANTIDOTE = register("antidote", new MedicineItem(MobEffects.POISON));
        ELIXIR = register("elixir", new MedicineItem(MobEffects.WEAKNESS));
        EYE_DROPS = register("eye_drops", new MedicineItem(MobEffects.BLINDNESS));
        TONIC = register("tonic", new MedicineItem(MobEffects.NAUSEA));

        for (String color : SPARKLER_COLORS) SPARKLERS.put(color, register("sparkler_" + color, new SparklerItem(color)));
        for (EnumDyeColor color : GLOW_STICK_COLORS) {
            GLOW_STICKS.put(color, register("glow_stick_" + EduBlocks.colorName(color), new GlowStickItem(color)));
        }
        for (EnumDyeColor color : EnumDyeColor.values()) {
            BALLOONS.put(color, register("balloon_" + EduBlocks.colorName(color), new BalloonItem(color)));
        }
    }

    public static Item compound(String id) {
        Item item = COMPOUNDS.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown compound " + id);
        return item;
    }

    public static List<Item> elementList() {
        return new ArrayList<>(Arrays.asList(ELEMENTS));
    }

    private EduItems() {
    }
}
