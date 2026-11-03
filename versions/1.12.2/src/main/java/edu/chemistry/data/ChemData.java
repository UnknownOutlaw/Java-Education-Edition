package edu.chemistry.data;

import java.util.HashMap;
import java.util.Map;

/** Generated from the Minecraft Education chemistry pack. Do not edit by hand. */
public final class ChemData {
    /** index = atomic number; 0 = unknown element */
    public static final String[] SYMBOLS = {"?", "H", "He", "Li", "Be", "B", "C", "N", "O", "F", "Ne", "Na", "Mg", "Al", "Si", "P", "S", "Cl", "Ar", "K", "Ca", "Sc", "Ti", "V", "Cr", "Mn", "Fe", "Co", "Ni", "Cu", "Zn", "Ga", "Ge", "As", "Se", "Br", "Kr", "Rb", "Sr", "Y", "Zr", "Nb", "Mo", "Tc", "Ru", "Rh", "Pd", "Ag", "Cd", "In", "Sn", "Sb", "Te", "I", "Xe", "Cs", "Ba", "La", "Ce", "Pr", "Nd", "Pm", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu", "Hf", "Ta", "W", "Re", "Os", "Ir", "Pt", "Au", "Hg", "Tl", "Pb", "Bi", "Po", "At", "Rn", "Fr", "Ra", "Ac", "Th", "Pa", "U", "Np", "Pu", "Am", "Cm", "Bk", "Cf", "Es", "Fm", "Md", "No", "Lr", "Rf", "Db", "Sg", "Bh", "Hs", "Mt", "Ds", "Rg", "Cn", "Nh", "Fl", "Mc", "Lv", "Ts", "Og"};
    public static final String[] NAMES = {"Unknown Element", "Hydrogen", "Helium", "Lithium", "Beryllium", "Boron", "Carbon", "Nitrogen", "Oxygen", "Fluorine", "Neon", "Sodium", "Magnesium", "Aluminum", "Silicon", "Phosphorus", "Sulfur", "Chlorine", "Argon", "Potassium", "Calcium", "Scandium", "Titanium", "Vanadium", "Chromium", "Manganese", "Iron", "Cobalt", "Nickel", "Copper", "Zinc", "Gallium", "Germanium", "Arsenic", "Selenium", "Bromine", "Krypton", "Rubidium", "Strontium", "Yttrium", "Zirconium", "Niobium", "Molybdenum", "Technetium", "Ruthenium", "Rhodium", "Palladium", "Silver", "Cadmium", "Indium", "Tin", "Antimony", "Tellurium", "Iodine", "Xenon", "Cesium", "Barium", "Lanthanum", "Cerium", "Praseodymium", "Neodymium", "Promethium", "Samarium", "Europium", "Gadolinium", "Terbium", "Dysprosium", "Holmium", "Erbium", "Thulium", "Ytterbium", "Lutetium", "Hafnium", "Tantalum", "Tungsten", "Rhenium", "Osmium", "Iridium", "Platinum", "Gold", "Mercury", "Thallium", "Lead", "Bismuth", "Polonium", "Astatine", "Radon", "Francium", "Radium", "Actinium", "Thorium", "Protactinium", "Uranium", "Neptunium", "Plutonium", "Americium", "Curium", "Berkelium", "Californium", "Einsteinium", "Fermium", "Mendelevium", "Nobelium", "Lawrencium", "Rutherfordium", "Dubnium", "Seaborgium", "Bohrium", "Hassium", "Meitnerium", "Darmstadtium", "Roentgenium", "Copernicium", "Nihonium", "Flerovium", "Moscovium", "Livermorium", "Tennessine", "Oganesson"};
    /** mass number of the main isotope */
    public static final int[] MASS = {0, 1, 4, 7, 9, 11, 12, 14, 16, 19, 20, 23, 24, 27, 28, 31, 32, 35, 40, 39, 40, 45, 48, 51, 52, 55, 56, 59, 58, 63, 64, 69, 74, 75, 80, 79, 84, 85, 88, 89, 90, 93, 98, 98, 102, 103, 106, 107, 114, 115, 120, 121, 130, 127, 132, 133, 138, 139, 140, 141, 142, 145, 152, 153, 158, 159, 164, 165, 166, 169, 174, 175, 180, 181, 184, 187, 192, 193, 195, 197, 202, 205, 208, 209, 209, 210, 222, 223, 226, 227, 232, 231, 238, 237, 244, 243, 247, 247, 251, 252, 257, 258, 259, 266, 267, 268, 269, 270, 269, 278, 281, 282, 285, 286, 289, 290, 293, 294, 294};

    public static final String[] COMPOUND_IDS = {"aluminum_oxide", "ammonia", "barium_sulfate", "benzene", "boron_trioxide", "calcium_bromide", "calcium_chloride", "cerium_chloride", "crude_oil", "glue", "hydrogen_peroxide", "hypochlorite", "iron_sulfide", "latex", "lithium_hydride", "luminol", "lye", "magnesium_nitrate", "magnesium_oxide", "polyethylene", "potassium_iodide", "soap", "sodium_acetate", "sodium_fluoride", "sodium_hydride", "sodium_hypochlorite", "sodium_oxide", "sulfate", "water", "salt", "mercuric_chloride", "potassium_chloride", "tungsten_chloride", "magnesium_salts", "garbage"};
    public static final String[] COMPOUND_FORMULAS = {"Al₂O₃", "NH₃", "BaSO₄", "C₆H₆", "B₂O₃", "CaBr₂", "CaCl₂", "CeCl₃", "C₉H₂₀", "C₅H₅NO₂", "H₂O₂", "ClO", "FeS", "C₅H₈", "LiH", "C₈H₇N₃O₂", "NaOH", "Mg(NO₃)₂", "MgO", "(C₂H₄)₅", "KI", "C₁₈H₃₅NaO₂", "C₂H₃NaO₂", "NaF", "NaH", "NaClO", "Na₂O", "SO₄", "H₂O", "NaCl", "HgCl₂", "KCl", "WCl₆", "MgSO₄", ""};
    /** compound creator recipes as (atomic number, count) pairs; empty = not made in the compound creator */
    public static final int[][] COMPOUND_RECIPES = {
        {13, 2, 8, 3},  // aluminum_oxide
        {7, 1, 1, 3},  // ammonia
        {56, 1, 16, 1, 8, 4},  // barium_sulfate
        {6, 6, 1, 6},  // benzene
        {5, 2, 8, 3},  // boron_trioxide
        {20, 1, 35, 2},  // calcium_bromide
        {20, 1, 17, 2},  // calcium_chloride
        {58, 1, 17, 3},  // cerium_chloride
        {6, 9, 1, 20},  // crude_oil
        {6, 5, 1, 5, 7, 1, 8, 2},  // glue
        {1, 2, 8, 2},  // hydrogen_peroxide
        {17, 1, 8, 1},  // hypochlorite
        {26, 1, 16, 1},  // iron_sulfide
        {6, 5, 1, 8},  // latex
        {3, 1, 1, 1},  // lithium_hydride
        {6, 8, 1, 7, 7, 3, 8, 2},  // luminol
        {11, 1, 8, 1, 1, 1},  // lye
        {12, 1, 7, 2, 8, 6},  // magnesium_nitrate
        {12, 1, 8, 1},  // magnesium_oxide
        {6, 10, 1, 20},  // polyethylene
        {19, 1, 53, 1},  // potassium_iodide
        {6, 18, 1, 35, 11, 1, 8, 2},  // soap
        {6, 2, 1, 3, 11, 1, 8, 2},  // sodium_acetate
        {11, 1, 9, 1},  // sodium_fluoride
        {11, 1, 1, 1},  // sodium_hydride
        {11, 1, 17, 1, 8, 1},  // sodium_hypochlorite
        {11, 2, 8, 1},  // sodium_oxide
        {16, 1, 8, 4},  // sulfate
        {1, 2, 8, 1},  // water
        {11, 1, 17, 1},  // salt
        {80, 1, 17, 2},  // mercuric_chloride
        {19, 1, 17, 1},  // potassium_chloride
        {74, 1, 17, 6},  // tungsten_chloride
        {},  // magnesium_salts
        {},  // garbage
    };
    /** element makeup used by the material reducer (includes lab-table products) */
    public static final int[][] COMPOUND_MAKEUP = {
        {13, 2, 8, 3},  // aluminum_oxide
        {7, 1, 1, 3},  // ammonia
        {56, 1, 16, 1, 8, 4},  // barium_sulfate
        {6, 6, 1, 6},  // benzene
        {5, 2, 8, 3},  // boron_trioxide
        {20, 1, 35, 2},  // calcium_bromide
        {20, 1, 17, 2},  // calcium_chloride
        {58, 1, 17, 3},  // cerium_chloride
        {6, 9, 1, 20},  // crude_oil
        {6, 5, 1, 5, 7, 1, 8, 2},  // glue
        {1, 2, 8, 2},  // hydrogen_peroxide
        {17, 1, 8, 1},  // hypochlorite
        {26, 1, 16, 1},  // iron_sulfide
        {6, 5, 1, 8},  // latex
        {3, 1, 1, 1},  // lithium_hydride
        {6, 8, 1, 7, 7, 3, 8, 2},  // luminol
        {11, 1, 8, 1, 1, 1},  // lye
        {12, 1, 7, 2, 8, 6},  // magnesium_nitrate
        {12, 1, 8, 1},  // magnesium_oxide
        {6, 10, 1, 20},  // polyethylene
        {19, 1, 53, 1},  // potassium_iodide
        {6, 18, 1, 35, 11, 1, 8, 2},  // soap
        {6, 2, 1, 3, 11, 1, 8, 2},  // sodium_acetate
        {11, 1, 9, 1},  // sodium_fluoride
        {11, 1, 1, 1},  // sodium_hydride
        {11, 1, 17, 1, 8, 1},  // sodium_hypochlorite
        {11, 2, 8, 1},  // sodium_oxide
        {16, 1, 8, 4},  // sulfate
        {1, 2, 8, 1},  // water
        {11, 1, 17, 1},  // salt
        {80, 1, 17, 2},  // mercuric_chloride
        {19, 1, 17, 1},  // potassium_chloride
        {74, 1, 17, 6},  // tungsten_chloride
        {12, 1, 16, 1, 8, 4},  // magnesium_salts
        {},  // garbage
    };
    /** vanilla items that the compound creator can make ("id@data value") */
    public static final String[] NATURAL_ITEMS = {"minecraft:coal@1", "minecraft:dye@0", "minecraft:sugar@0"};
    public static final int[][] NATURAL_RECIPES = {{6, 7, 1, 4, 8, 1}, {26, 1, 16, 1, 8, 4}, {6, 6, 1, 12, 8, 6}};

    /** material reducer table: "item id@data value" -> (atomic number, count) pairs (items without subtypes use @0) */
    public static final Map<String, int[]> REDUCTIONS = new HashMap<>();
    /** extra item returned by the reducer (e.g. the empty bucket) */
    public static final Map<String, String> REDUCTION_EXTRAS = new HashMap<>();

    static {
        REDUCTIONS.put("minecraft:log2@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@4", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@4", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:acacia_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:stone@5", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:log@2", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@2", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@2", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:birch_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:black_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@15", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:blue_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@11", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:brown_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@12", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:coal@1", new int[] {6, 7, 1, 4, 8, 1});
        REDUCTIONS.put("minecraft:quartz_block@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:red_sandstone@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:sandstone@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:clay@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:clay_ball@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:coal@0", new int[] {1, 6, 6, 50, 8, 43, 7, 1});
        REDUCTIONS.put("minecraft:coal_block@0", new int[] {1, 6, 6, 50, 8, 43, 7, 1});
        REDUCTIONS.put("minecraft:coal_ore@0", new int[] {1, 6, 6, 50, 8, 43, 7, 1});
        REDUCTIONS.put("minecraft:cobblestone@0", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTIONS.put("minecraft:stone_slab@3", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTIONS.put("minecraft:stone_stairs@0", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTIONS.put("minecraft:cobblestone_wall@0", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTIONS.put("minecraft:red_sandstone@2", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:sandstone@2", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:cyan_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@9", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:log2@1", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@5", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@5", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:dark_oak_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:diamond@0", new int[] {6, 100});
        REDUCTIONS.put("minecraft:diamond_block@0", new int[] {6, 100});
        REDUCTIONS.put("minecraft:diamond_ore@0", new int[] {6, 64, 14, 12, 8, 24});
        REDUCTIONS.put("minecraft:stone@3", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:dirt@0", new int[] {14, 21, 20, 8, 15, 3, 7, 3, 26, 13, 12, 6, 30, 2, 29, 2, 8, 42});
        REDUCTIONS.put("minecraft:emerald@0", new int[] {13, 15, 4, 25, 14, 20, 8, 40});
        REDUCTIONS.put("minecraft:emerald_block@0", new int[] {13, 15, 4, 25, 14, 20, 8, 40});
        REDUCTIONS.put("minecraft:emerald_ore@0", new int[] {13, 15, 4, 25, 14, 20, 8, 40});
        REDUCTIONS.put("minecraft:end_stone@0", new int[] {14, 59, 6, 13, 0, 28});
        REDUCTIONS.put("minecraft:glowstone@0", new int[] {18, 20, 5, 20, 36, 20, 10, 20, 0, 20});
        REDUCTIONS.put("minecraft:glowstone_dust@0", new int[] {18, 20, 5, 20, 36, 20, 10, 20, 0, 20});
        REDUCTIONS.put("minecraft:gold_block@0", new int[] {79, 100});
        REDUCTIONS.put("minecraft:gold_ingot@0", new int[] {79, 100});
        REDUCTIONS.put("minecraft:gold_nugget@0", new int[] {79, 100});
        REDUCTIONS.put("minecraft:gold_ore@0", new int[] {79, 64, 14, 12, 8, 24});
        REDUCTIONS.put("minecraft:stone@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:grass@0", new int[] {6, 15, 8, 70, 7, 8, 15, 7});
        REDUCTIONS.put("minecraft:gravel@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:gray_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@7", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:green_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@13", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:ice@0", new int[] {1, 67, 8, 33});
        REDUCTIONS.put("minecraft:dye@0", new int[] {26, 1, 16, 1, 8, 4});
        REDUCTIONS.put("minecraft:iron_block@0", new int[] {26, 100});
        REDUCTIONS.put("minecraft:iron_ingot@0", new int[] {26, 100});
        REDUCTIONS.put("minecraft:iron_nugget@0", new int[] {26, 100});
        REDUCTIONS.put("minecraft:iron_ore@0", new int[] {26, 64, 14, 12, 8, 24});
        REDUCTIONS.put("minecraft:log@3", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@3", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@3", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:jungle_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:lapis_block@0", new int[] {11, 13, 16, 8, 13, 13, 8, 53, 14, 13});
        REDUCTIONS.put("minecraft:dye@4", new int[] {11, 13, 16, 8, 13, 13, 8, 53, 14, 13});
        REDUCTIONS.put("minecraft:lapis_ore@0", new int[] {11, 13, 16, 8, 13, 13, 8, 53, 14, 13});
        REDUCTIONS.put("minecraft:lava_bucket@0", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTION_EXTRAS.put("minecraft:lava_bucket@0", "minecraft:bucket@0");
        REDUCTIONS.put("minecraft:light_blue_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@3", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:silver_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@8", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:lime_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@5", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:magenta_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@2", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:magma@0", new int[] {8, 47, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2});
        REDUCTIONS.put("minecraft:mossy_cobblestone@0", new int[] {8, 45, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2, 6, 2});
        REDUCTIONS.put("minecraft:cobblestone_wall@1", new int[] {8, 45, 14, 28, 13, 8, 26, 5, 20, 4, 11, 3, 19, 3, 12, 2, 6, 2});
        REDUCTIONS.put("minecraft:mycelium@0", new int[] {6, 15, 8, 70, 7, 8, 15, 7});
        REDUCTIONS.put("minecraft:quartz_ore@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:netherrack@0", new int[] {14, 64, 8, 18, 80, 15, 0, 3});
        REDUCTIONS.put("minecraft:log@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:oak_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:obsidian@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:orange_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@1", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:packed_ice@0", new int[] {1, 67, 8, 33});
        REDUCTIONS.put("minecraft:pink_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@6", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stone@6", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone@4", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone@2", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:purple_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@10", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:quartz@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:quartz_block@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:quartz_block@2", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone_slab@7", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:quartz_stairs@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:red_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:sand@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:red_sandstone@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone_slab2@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:red_sandstone_stairs@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stained_hardened_clay@14", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:redstone@0", new int[] {6, 31, 92, 31, 0, 38});
        REDUCTIONS.put("minecraft:redstone_block@0", new int[] {6, 31, 92, 31, 0, 38});
        REDUCTIONS.put("minecraft:redstone_ore@0", new int[] {6, 31, 92, 31, 0, 38});
        REDUCTIONS.put("minecraft:sand@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:sandstone@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone_slab@1", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:sandstone_stairs@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:double_stone_slab@15", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:double_stone_slab2@8", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:double_stone_slab@9", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:double_stone_slab@8", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:stone_slab@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:snow_layer@0", new int[] {1, 67, 8, 33});
        REDUCTIONS.put("minecraft:snow@0", new int[] {1, 67, 8, 33});
        REDUCTIONS.put("minecraft:snowball@0", new int[] {1, 67, 8, 33});
        REDUCTIONS.put("minecraft:soul_sand@0", new int[] {14, 37, 8, 3, 0, 60});
        REDUCTIONS.put("minecraft:log@1", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:planks@1", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:wooden_slab@1", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:spruce_stairs@0", new int[] {6, 49, 1, 6, 8, 44, 7, 1});
        REDUCTIONS.put("minecraft:stone@0", new int[] {14, 33, 8, 67});
        REDUCTIONS.put("minecraft:sugar@0", new int[] {6, 6, 1, 12, 8, 6});
        REDUCTIONS.put("minecraft:hardened_clay@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:water_bucket@0", new int[] {1, 67, 8, 33});
        REDUCTION_EXTRAS.put("minecraft:water_bucket@0", "minecraft:bucket@0");
        REDUCTIONS.put("minecraft:white_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:yellow_glazed_terracotta@0", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
        REDUCTIONS.put("minecraft:stained_hardened_clay@4", new int[] {14, 77, 13, 17, 26, 3, 12, 1, 20, 1, 8, 1});
    }

    private ChemData() {
    }
}
