package edu.chemistry.registry;

import edu.chemistry.EduRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

/**
 * One "Education Edition" creative tab. Inside it, side tabs (drawn by the client) pick a category. Like Bedrock, its
 * items only show up (in the tab and in search) in worlds with Education Edition turned on.
 */
public final class EduTabs {
    public static CreativeTabs CHEMISTRY;

    public static final class Category {
        public final String key;
        public final Supplier<Item> icon;
        public final Supplier<List<Item>> items;

        Category(String key, Supplier<Item> icon, Supplier<List<Item>> items) {
            this.key = key;
            this.icon = icon;
            this.items = items;
        }

        public String titleKey() {
            return "itemGroup.edu.category." + this.key;
        }
    }

    public static final List<Category> CATEGORIES = new ArrayList<>();
    /** which side tab is open (-1 = everything); set by the client */
    public static volatile int selected = 0;

    private static List<Item> list(Object... parts) {
        List<Item> out = new ArrayList<>();
        for (Object o : parts) {
            if (o instanceof Item) out.add((Item) o);
            else if (o instanceof Collection) for (Object x : (Collection<?>) o) out.add((Item) x);
            else if (o instanceof Item[]) out.addAll(Arrays.asList((Item[]) o));
        }
        return out;
    }

    /** Education Edition's creative order: by Bedrock data value (salt = 0 ... sodium hypochlorite = 37) */
    private static final List<String> COMPOUND_ORDER = Arrays.asList("salt", "sodium_oxide", "lye", "magnesium_nitrate", "iron_sulfide",
        "lithium_hydride", "sodium_hydride", "calcium_bromide", "magnesium_oxide", "sodium_acetate", "luminol", "aluminum_oxide",
        "boron_trioxide", "soap", "polyethylene", "garbage", "magnesium_salts", "sulfate", "barium_sulfate", "potassium_chloride",
        "mercuric_chloride", "cerium_chloride", "tungsten_chloride", "calcium_chloride", "water", "glue", "hypochlorite", "crude_oil",
        "latex", "potassium_iodide", "sodium_fluoride", "benzene", "hydrogen_peroxide", "ammonia", "sodium_hypochlorite");

    private static List<Item> compounds() {
        List<Item> out = new ArrayList<>();
        for (String id : COMPOUND_ORDER) out.add(EduItems.compound(id));
        // anything not in Bedrock's list goes at the end
        for (Item item : EduItems.COMPOUNDS.values()) if (!out.contains(item)) out.add(item);
        return out;
    }

    /** the Products tab, laid out like Education Edition's creative inventory */
    private static List<Item> products() {
        List<Item> out = list(EduItems.SUPER_FERTILIZER, EduItems.ICE_BOMB, EduItems.BLEACH,
            EduItems.UNDERWATER_TORCH, EduItems.UNDERWATER_TNT, EduItems.HEAT_BLOCK);
        for (String c : Arrays.asList("blue", "purple", "red", "green")) out.add(EduItems.COLORED_TORCHES.get(c));
        out.addAll(list(EduItems.EYE_DROPS, EduItems.TONIC, EduItems.ANTIDOTE, EduItems.ELIXIR));
        out.add(EduItems.HARD_GLASS);
        out.add(EduItems.HARD_GLASS_PANE);
        for (EnumDyeColor c : EnumDyeColor.values()) out.add(EduItems.HARD_STAINED_GLASS.get(c));
        for (EnumDyeColor c : EnumDyeColor.values()) out.add(EduItems.HARD_STAINED_GLASS_PANE.get(c));
        for (EnumDyeColor c : EnumDyeColor.values()) out.add(EduItems.BALLOONS.get(c));
        // glow sticks run backwards through the dye colours (red first, white last)
        List<EnumDyeColor> sticks = new ArrayList<>(EduItems.GLOW_STICK_COLORS);
        Collections.reverse(sticks);
        for (EnumDyeColor c : sticks) out.add(EduItems.GLOW_STICKS.get(c));
        for (String c : Arrays.asList("blue", "green", "orange", "purple", "red")) out.add(EduItems.SPARKLERS.get(c));
        return out;
    }

    /** every item in the mod, in category order */
    public static List<Item> allItems() {
        List<Item> out = new ArrayList<>();
        for (Category c : CATEGORIES) out.addAll(c.items.get());
        return out;
    }

    static void init() {
        if (CHEMISTRY != null) return;
        CATEGORIES.add(new Category("education", () -> EduItems.SLATE, () -> list(EduItems.GUIDE_BOOK, EduItems.BORDER, EduItems.ALLOW, EduItems.DENY,
            EduItems.SLATE, EduItems.POSTER, EduItems.BOARD, EduItems.CAMERA, EduItems.PORTFOLIO, EduItems.NPC_SPAWN_EGG,
            EduItems.AGENT_SPAWN_EGG)));
        CATEGORIES.add(new Category("lab", () -> EduItems.ELEMENT_CONSTRUCTOR, () -> list(EduItems.ELEMENT_CONSTRUCTOR,
            EduItems.COMPOUND_CREATOR, EduItems.LAB_TABLE, EduItems.MATERIAL_REDUCER)));
        CATEGORIES.add(new Category("elements", () -> EduItems.ELEMENTS[1], () -> list((Object) EduItems.ELEMENTS)));
        CATEGORIES.add(new Category("compounds", () -> EduItems.compound("water"), EduTabs::compounds));
        CATEGORIES.add(new Category("items", () -> EduItems.BALLOONS.get(EnumDyeColor.RED), EduTabs::products));

        CHEMISTRY = new CreativeTabs("edu.chemistry") {
            @Override
            public ItemStack createIcon() {
                return new ItemStack(EduItems.GUIDE_BOOK);
            }

            @Override
            public void displayAllRelevantItems(NonNullList<ItemStack> items) {
                if (!EduRules.clientEnabled) return;
                int sel = selected;
                List<Item> source = sel >= 0 && sel < CATEGORIES.size() ? CATEGORIES.get(sel).items.get() : allItems();
                for (Item item : source) items.add(new ItemStack(item));
            }
        };
        showItems(false);
    }

    /** puts the mod's items in the creative tab (and search), or takes them out */
    public static void showItems(boolean show) {
        for (Item item : allItems()) item.setCreativeTab(show ? CHEMISTRY : null);
    }

    private EduTabs() {
    }
}
