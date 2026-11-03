package edu.chemistry.client;

import edu.chemistry.EduMod;
import edu.chemistry.client.gui.GuiUtil;
import edu.chemistry.registry.EduTabs;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.util.SearchTree;
import net.minecraft.client.util.SearchTreeManager;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;

/** The side tabs on the left of the creative inventory while the Education Edition tab is open. */
public final class CreativeSideTabs {
    /** the side tabs are vanilla's creative tabs turned on their side: 32 x 26, one every 27 pixels */
    public static final int TAB_W = 32;
    public static final int TAB_H = 26;
    public static final int TAB_STEP = 27;
    private static final int OVERLAP = 4;
    private static final ResourceLocation SELECTED_FIRST = EduMod.id("textures/gui/sidetabs/selected_first.png");
    private static final ResourceLocation SELECTED = EduMod.id("textures/gui/sidetabs/selected.png");
    private static final ResourceLocation UNSELECTED_FIRST = EduMod.id("textures/gui/sidetabs/unselected_first.png");
    private static final ResourceLocation UNSELECTED = EduMod.id("textures/gui/sidetabs/unselected.png");
    /** where the side tabs were last drawn, as {x, y, width, height}, or null when they're not showing (for JEI) */
    public static int[] shownArea;
    private static Method setTab;

    private static boolean open(GuiContainerCreative gui) {
        return EduTabs.CHEMISTRY != null && gui.getSelectedTabIndex() == EduTabs.CHEMISTRY.getIndex();
    }

    private static int left(GuiContainerCreative gui) {
        return gui.getGuiLeft() - TAB_W + OVERLAP;
    }

    @SubscribeEvent
    public void draw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!(event.getGui() instanceof GuiContainerCreative)) {
            return;
        }
        GuiContainerCreative gui = (GuiContainerCreative) event.getGui();
        if (!open(gui)) {
            shownArea = null;
            return;
        }
        List<EduTabs.Category> cats = EduTabs.CATEGORIES;
        int x = left(gui);
        shownArea = new int[] {x, gui.getGuiTop(), TAB_W - OVERLAP, cats.size() * TAB_STEP};
        String hovered = null;
        for (int i = 0; i < cats.size(); i++) {
            int y = gui.getGuiTop() + i * TAB_STEP;
            boolean sel = i == EduTabs.selected;
            ResourceLocation tex = sel ? (i == 0 ? SELECTED_FIRST : SELECTED) : (i == 0 ? UNSELECTED_FIRST : UNSELECTED);
            int w = sel ? TAB_W : TAB_W - OVERLAP;
            GuiUtil.blit(tex, x, y, 0, 0, w, TAB_H, TAB_W, TAB_H);
            GuiUtil.item(new ItemStack(cats.get(i).icon.get()), x + 9, y + 5);
            if (GuiUtil.in(event.getMouseX(), event.getMouseY(), x, y, TAB_W - OVERLAP, TAB_H)) hovered = I18n.format(cats.get(i).titleKey());
        }
        if (hovered != null) GuiUtil.tooltip(gui, hovered, event.getMouseX(), event.getMouseY());
    }

    @SubscribeEvent
    public void click(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiContainerCreative) || !Mouse.getEventButtonState() || Mouse.getEventButton() != 0) return;
        GuiContainerCreative gui = (GuiContainerCreative) event.getGui();
        if (!open(gui)) return;
        int mx = Mouse.getEventX() * gui.width / Minecraft.getMinecraft().displayWidth;
        int my = gui.height - Mouse.getEventY() * gui.height / Minecraft.getMinecraft().displayHeight - 1;
        int x = left(gui);
        for (int i = 0; i < EduTabs.CATEGORIES.size(); i++) {
            int y = gui.getGuiTop() + i * TAB_STEP;
            if (GuiUtil.in(mx, my, x, y, TAB_W - OVERLAP, TAB_H)) {
                EduTabs.selected = i;
                refill(gui);
                event.setCanceled(true);
                return;
            }
        }
    }

    /** shows the chosen category: the creative screen fills its grid again for the tab */
    private static void refill(GuiContainerCreative gui) {
        try {
            if (setTab == null) {
                for (String name : new String[] {"func_147050_b", "setCurrentCreativeTab"}) {
                    try {
                        setTab = GuiContainerCreative.class.getDeclaredMethod(name, CreativeTabs.class);
                        break;
                    } catch (NoSuchMethodException ignored) {
                        // try the other name
                    }
                }
                setTab.setAccessible(true);
            }
            setTab.invoke(gui, EduTabs.CHEMISTRY);
        } catch (ReflectiveOperationException | RuntimeException e) {
            EduMod.LOG.warn("Couldn't switch the creative category", e);
        }
    }

    /**
     * The creative search finds items through a search tree made when the game starts. The mod's items are only in it
     * while Education Edition is on, so it's made again whenever that changes (the same way the game makes it).
     */
    static void rebuildSearch() {
        Minecraft mc = Minecraft.getMinecraft();
        SearchTree<ItemStack> tree = new SearchTree<>(
            stack -> stack.getTooltip(null, ITooltipFlag.TooltipFlags.NORMAL).stream().map(TextFormatting::getTextWithoutFormattingCodes)
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList()),
            stack -> Collections.singleton(Item.REGISTRY.getNameForObject(stack.getItem())));
        NonNullList<ItemStack> all = NonNullList.create();
        for (Item item : Item.REGISTRY) {
            try {
                item.getSubItems(CreativeTabs.SEARCH, all);
            } catch (RuntimeException ignored) {
                // a broken item shouldn't stop the search
            }
        }
        for (ItemStack s : all) tree.add(s);
        tree.recalculate();
        mc.getSearchTreeManager().register(SearchTreeManager.ITEMS, tree);
    }
}
