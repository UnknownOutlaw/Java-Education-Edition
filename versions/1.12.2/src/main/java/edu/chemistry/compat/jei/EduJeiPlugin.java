package edu.chemistry.compat.jei;

import edu.chemistry.EduMod;
import edu.chemistry.EduRules;
import edu.chemistry.client.CreativeSideTabs;
import edu.chemistry.client.gui.EduContainerScreen;
import edu.chemistry.data.ChemData;
import edu.chemistry.data.Chemistry;
import edu.chemistry.data.LabReactions;
import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduTabs;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredientRegistry;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * JEI support (only loaded when JEI is installed: JEI finds the {@link JEIPlugin} annotation): the Compound Creator, Lab
 * Table, Material Reducer and Element Constructor get their own recipe pages, the tables show up as their crafting
 * stations, items without a recipe get an info page, and JEI keeps clear of the creative side tabs and the tables'
 * recipe books.
 */
@JEIPlugin
public class EduJeiPlugin implements IModPlugin {
    public static final String COMPOUND = EduMod.MOD_ID + ".compound_creator";
    public static final String LAB = EduMod.MOD_ID + ".lab_table";
    public static final String REDUCER = EduMod.MOD_ID + ".material_reducer";
    public static final String CONSTRUCTOR = EduMod.MOD_ID + ".element_constructor";

    /** one recipe on a page: what goes in (with how many), what comes out, and an optional line of text */
    public static final class Reaction implements IRecipeWrapper {
        final List<ItemStack> inputs;
        final List<ItemStack> outputs;
        final String note;
        int width;
        int textY;

        Reaction(List<ItemStack> inputs, List<ItemStack> outputs, String note) {
            this.inputs = inputs;
            this.outputs = outputs;
            this.note = note;
        }

        @Override
        public void getIngredients(IIngredients ingredients) {
            ingredients.setInputs(VanillaTypes.ITEM, this.inputs);
            ingredients.setOutputs(VanillaTypes.ITEM, this.outputs);
        }

        @Override
        public void drawInfo(Minecraft mc, int width, int height, int mouseX, int mouseY) {
            if (this.note == null) return;
            String text = this.note.startsWith("#") ? I18n.format(this.note.substring(1).split("\\|")[0], (Object[]) args(this.note)) : this.note;
            mc.fontRenderer.drawString(text, (width - mc.fontRenderer.getStringWidth(text)) / 2, height - 9, 0x808080);
        }

        private static Object[] args(String note) {
            String[] parts = note.substring(1).split("\\|");
            Object[] out = new Object[parts.length - 1];
            System.arraycopy(parts, 1, out, 0, out.length);
            return out;
        }
    }

    private static IIngredientRegistry ingredients;
    private static boolean listed;

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
            new Category(COMPOUND, gui, EduItems.COMPOUND_CREATOR, 4, 1, true),
            new Category(LAB, gui, EduItems.LAB_TABLE, 4, 1, false),
            new Category(REDUCER, gui, EduItems.MATERIAL_REDUCER, 1, 3, false),
            new Category(CONSTRUCTOR, gui, EduItems.ELEMENT_CONSTRUCTOR, 0, 1, true));
    }

    private static ItemStack element(int z, int count) {
        return new ItemStack(EduItems.ELEMENTS[z], count);
    }

    private static List<ItemStack> elements(int[] pairs) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) out.add(element(pairs[i], pairs[i + 1]));
        return out;
    }

    @Override
    public void register(IModRegistry registry) {
        ingredients = registry.getIngredientRegistry();
        List<Reaction> compounds = new ArrayList<>();
        for (int i = 0; i < ChemData.COMPOUND_IDS.length; i++) {
            int[] recipe = ChemData.COMPOUND_RECIPES[i];
            if (recipe.length == 0) continue;
            String f = ChemData.COMPOUND_FORMULAS[i];
            compounds.add(new Reaction(elements(recipe), Collections.singletonList(new ItemStack(EduItems.compound(ChemData.COMPOUND_IDS[i]))),
                f.isEmpty() ? null : f));
        }
        for (int i = 0; i < ChemData.NATURAL_ITEMS.length; i++) {
            compounds.add(new Reaction(elements(ChemData.NATURAL_RECIPES[i]), Collections.singletonList(Chemistry.stack(ChemData.NATURAL_ITEMS[i], 1)), null));
        }
        registry.addRecipes(compounds, COMPOUND);

        List<Reaction> lab = new ArrayList<>();
        for (LabReactions.Shown r : LabReactions.shown()) lab.add(new Reaction(r.inputs, Collections.singletonList(r.result), null));
        registry.addRecipes(lab, LAB);

        // material reducer: every block or item it can break down (sorted by id), and every compound
        List<Reaction> reduce = new ArrayList<>();
        Map<String, int[]> sorted = new TreeMap<>(ChemData.REDUCTIONS);
        for (String key : sorted.keySet()) {
            ItemStack in = Chemistry.stack(key, 1);
            if (in.isEmpty()) continue;
            List<ItemStack> out = Chemistry.reduce(in);
            if (!out.isEmpty()) reduce.add(new Reaction(Collections.singletonList(in), out, null));
        }
        for (String id : ChemData.COMPOUND_IDS) {
            ItemStack in = new ItemStack(EduItems.compound(id));
            List<ItemStack> out = Chemistry.reduce(in);
            if (!out.isEmpty()) reduce.add(new Reaction(Collections.singletonList(in), out, null));
        }
        registry.addRecipes(reduce, REDUCER);

        // element constructor: how many protons, neutrons and electrons make each element
        List<Reaction> build = new ArrayList<>();
        for (int z = 1; z < EduItems.ELEMENTS.length; z++) {
            int neutrons = Math.max(0, ChemData.MASS[z] - z);
            build.add(new Reaction(Collections.<ItemStack>emptyList(), Collections.singletonList(element(z, 1)),
                "#jei.edu.element_constructor.particles|" + z + "|" + neutrons + "|" + z));
        }
        registry.addRecipes(build, CONSTRUCTOR);

        registry.addRecipeCatalyst(new ItemStack(EduItems.COMPOUND_CREATOR), COMPOUND);
        registry.addRecipeCatalyst(new ItemStack(EduItems.LAB_TABLE), LAB);
        registry.addRecipeCatalyst(new ItemStack(EduItems.MATERIAL_REDUCER), REDUCER);
        registry.addRecipeCatalyst(new ItemStack(EduItems.ELEMENT_CONSTRUCTOR), CONSTRUCTOR);
        EduMod.LOG.info("JEI: added {} Compound Creator, {} Lab Table, {} Material Reducer and {} Element Constructor recipes",
            compounds.size(), lab.size(), reduce.size(), build.size());

        info(registry, EduItems.MATERIAL_REDUCER, "material_reducer");
        info(registry, EduItems.SLATE, "chalkboard");
        info(registry, EduItems.POSTER, "chalkboard");
        info(registry, EduItems.BOARD, "chalkboard");
        info(registry, EduItems.ALLOW, "allow");
        info(registry, EduItems.DENY, "deny");
        info(registry, EduItems.BORDER, "border");
        info(registry, EduItems.NPC_SPAWN_EGG, "npc");
        info(registry, EduItems.AGENT_SPAWN_EGG, "agent");
        info(registry, EduItems.CAMERA, "camera");
        info(registry, EduItems.PORTFOLIO, "portfolio");

        // keep JEI's panels off the tables' recipe books, and off the creative side tabs
        registry.addAdvancedGuiHandlers(new IAdvancedGuiHandler<EduContainerScreen>() {
            @Override
            public Class<EduContainerScreen> getGuiContainerClass() {
                return EduContainerScreen.class;
            }

            @Override
            public List<Rectangle> getGuiExtraAreas(EduContainerScreen screen) {
                List<Rectangle> out = new ArrayList<>();
                for (Object o : screen.extraAreas()) {
                    int[] r = (int[]) o;
                    out.add(new Rectangle(r[0], r[1], r[2], r[3]));
                }
                return out;
            }
        }, new IAdvancedGuiHandler<GuiContainerCreative>() {
            @Override
            public Class<GuiContainerCreative> getGuiContainerClass() {
                return GuiContainerCreative.class;
            }

            @Override
            public List<Rectangle> getGuiExtraAreas(GuiContainerCreative screen) {
                int[] r = CreativeSideTabs.shownArea;
                return r == null ? null : Collections.singletonList(new Rectangle(r[0], r[1], r[2], r[3]));
            }
        });
    }

    private static void info(IModRegistry registry, Item item, String key) {
        registry.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, "jei.edu.info." + key);
    }

    // The Education Edition items are only in the creative tab while the world has Education Edition turned on, so
    // JEI can miss them; once JEI is running they're added to (or taken out of) its list to match.
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        listed = false;
        for (ItemStack s : ingredients.getAllIngredients(VanillaTypes.ITEM)) {
            if (s.getItem() == EduItems.LAB_TABLE) {
                listed = true;
                break;
            }
        }
        EduRules.onClientEnabledChanged = EduJeiPlugin::syncItemList;
        syncItemList();
    }

    private static void syncItemList() {
        if (ingredients == null) return;
        boolean want = EduRules.clientEnabled;
        if (want == listed) return;
        List<ItemStack> stacks = new ArrayList<>();
        for (Item item : EduTabs.allItems()) stacks.add(new ItemStack(item));
        try {
            if (want) ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM, stacks);
            else ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM, stacks);
            listed = want;
        } catch (RuntimeException e) {
            EduMod.LOG.warn("Couldn't update JEI's item list", e);
        }
    }

    /** A page of recipes: the ingredients in a row, an arrow, then what comes out (in a grid if there's a lot). */
    private static final class Category implements IRecipeCategory<Reaction> {
        private static final int TEXT_H = 11;
        private static final ResourceLocation ARROW = new ResourceLocation("textures/gui/container/crafting_table.png");
        private final String uid;
        private final String title;
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable arrow;
        private final IDrawable slot;
        private final int inCols;
        private final int outRows;
        private final int width;

        Category(String uid, IGuiHelper gui, Item station, int inCols, int outRows, boolean note) {
            this.uid = uid;
            this.title = new ItemStack(station).getDisplayName();
            this.inCols = inCols;
            this.outRows = outRows;
            this.width = Math.max(rowWidth(inCols), note ? 170 : 0);
            this.background = gui.createBlankDrawable(this.width, outRows * 18 + (note ? TEXT_H : 0));
            this.icon = gui.createDrawableIngredient(new ItemStack(station));
            this.arrow = gui.createDrawable(ARROW, 90, 35, 22, 15);
            this.slot = gui.getSlotDrawable();
        }

        private static int rowWidth(int inCols) {
            return Math.max(inCols * 18, 18) + 4 + 24 + 4 + 3 * 18;
        }

        private int offset() {
            return (this.width - rowWidth(this.inCols)) / 2;
        }

        private int arrowX() {
            return this.offset() + Math.max(this.inCols * 18, 18) + 4;
        }

        @Override
        public String getUid() {
            return this.uid;
        }

        @Override
        public String getTitle() {
            return this.title;
        }

        @Override
        public String getModName() {
            return "Education Edition";
        }

        @Override
        public IDrawable getBackground() {
            return this.background;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void drawExtras(Minecraft mc) {
            this.arrow.draw(mc, this.arrowX() + 1, (this.outRows * 18 - 15) / 2);
        }

        @Override
        public void setRecipe(IRecipeLayout layout, Reaction recipe, IIngredients ingredients) {
            IGuiItemStackGroup items = layout.getItemStacks();
            int rowsH = this.outRows * 18;
            int n = recipe.inputs.size();
            int inY = (rowsH - 18) / 2;
            int inX = this.offset() + Math.max(this.inCols * 18, 18) - n * 18;
            int index = 0;
            for (int i = 0; i < n; i++) {
                items.init(index, true, inX + i * 18, inY);
                items.setBackground(index, this.slot);
                items.set(index++, recipe.inputs.get(i));
            }
            int outs = recipe.outputs.size();
            int cols = Math.min(3, Math.max(1, outs));
            int rows = (outs + cols - 1) / cols;
            int ox = this.arrowX() + 24 + 4;
            int oy = (rowsH - rows * 18) / 2;
            for (int i = 0; i < outs; i++) {
                items.init(index, false, ox + (i % cols) * 18, oy + (i / cols) * 18);
                items.setBackground(index, this.slot);
                items.set(index++, recipe.outputs.get(i));
            }
        }
    }
}
