package edu.chemistry.registry;

import edu.chemistry.EduMod;
import edu.chemistry.block.BorderBlock;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.block.ChemistryTableBlock;
import edu.chemistry.block.EduBlock;
import edu.chemistry.block.EduTorchBlock;
import edu.chemistry.block.HardGlassBlock;
import edu.chemistry.block.HeatBlock;
import edu.chemistry.block.PermissionBlock;
import edu.chemistry.block.UnderwaterTntBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.item.EnumDyeColor;

public final class EduBlocks {
    /** element_0 (unknown) .. element_118 (oganesson) */
    public static final Block[] ELEMENTS = new Block[119];

    public static Block ELEMENT_CONSTRUCTOR;
    public static Block COMPOUND_CREATOR;
    public static Block LAB_TABLE;
    public static Block MATERIAL_REDUCER;
    public static Block HEAT_BLOCK;
    public static Block UNDERWATER_TNT;
    public static Block UNDERWATER_TORCH;

    public static Block HARD_GLASS;
    public static Block SLATE;
    public static Block ALLOW;
    public static Block DENY;
    public static Block BORDER;
    public static Block POSTER;
    public static Block BOARD;
    public static Block HARD_GLASS_PANE;
    public static final Map<EnumDyeColor, Block> HARD_STAINED_GLASS = new EnumMap<>(EnumDyeColor.class);
    public static final Map<EnumDyeColor, Block> HARD_STAINED_GLASS_PANE = new EnumMap<>(EnumDyeColor.class);

    public static final Map<String, Block> COLORED_TORCHES = new LinkedHashMap<>();
    public static final List<String> TORCH_COLORS = Arrays.asList("blue", "red", "purple", "green");

    static final List<Block> ALL = new ArrayList<>();

    /** today's dye colour names (1.12 calls light gray "silver") */
    public static String colorName(EnumDyeColor color) {
        return color == EnumDyeColor.SILVER ? "light_gray" : color.getName();
    }

    static Block register(String name, Block block) {
        block.setRegistryName(EduMod.id(name));
        block.setTranslationKey(EduMod.MOD_ID + "." + name);
        ALL.add(block);
        return block;
    }

    static void init() {
        if (!ALL.isEmpty()) return;
        for (int z = 0; z <= 118; z++) {
            ELEMENTS[z] = register("element_" + z, new EduBlock(Material.ROCK, MapColor.SILVER, SoundType.STONE).strength(1.0F, 6.0F));
        }

        ELEMENT_CONSTRUCTOR = register("element_constructor", new ChemistryTableBlock(ChemistryTableBlock.Kind.ELEMENT_CONSTRUCTOR, MapColor.IRON, true));
        COMPOUND_CREATOR = register("compound_creator", new ChemistryTableBlock(ChemistryTableBlock.Kind.COMPOUND_CREATOR, MapColor.IRON, false));
        LAB_TABLE = register("lab_table", new ChemistryTableBlock(ChemistryTableBlock.Kind.LAB_TABLE, MapColor.WOOD, true));
        MATERIAL_REDUCER = register("material_reducer", new ChemistryTableBlock(ChemistryTableBlock.Kind.MATERIAL_REDUCER, MapColor.IRON, true));

        HEAT_BLOCK = register("heat_block", new HeatBlock());
        UNDERWATER_TNT = register("underwater_tnt", new UnderwaterTntBlock());
        UNDERWATER_TORCH = register("underwater_torch", new EduTorchBlock(true));
        for (String color : TORCH_COLORS) {
            COLORED_TORCHES.put(color, register("colored_torch_" + color, new EduTorchBlock(false)));
        }

        for (ChalkboardBlock.Size size : ChalkboardBlock.Size.values()) {
            Block b = register(size.name, new ChalkboardBlock(size));
            switch (size) {
                case SLATE:
                    SLATE = b;
                    break;
                case POSTER:
                    POSTER = b;
                    break;
                default:
                    BOARD = b;
                    break;
            }
        }

        // Education's permission blocks: unbreakable except by World Builders, can't be pushed, drop nothing
        ALLOW = register("allow", new PermissionBlock(MapColor.YELLOW));
        DENY = register("deny", new PermissionBlock(MapColor.GRAY));
        BORDER = register("border_block", new BorderBlock());

        HARD_GLASS = register("hard_glass", new HardGlassBlock.Glass(false, MapColor.AIR));
        HARD_GLASS_PANE = register("hard_glass_pane", new HardGlassBlock.Pane(false));
        for (EnumDyeColor color : EnumDyeColor.values()) {
            HARD_STAINED_GLASS.put(color, register("hard_" + colorName(color) + "_stained_glass",
                new HardGlassBlock.Glass(true, MapColor.getBlockColor(color))));
        }
        for (EnumDyeColor color : EnumDyeColor.values()) {
            HARD_STAINED_GLASS_PANE.put(color, register("hard_" + colorName(color) + "_stained_glass_pane", new HardGlassBlock.Pane(true)));
        }
    }

    private EduBlocks() {
    }
}
