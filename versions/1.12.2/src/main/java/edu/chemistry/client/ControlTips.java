package edu.chemistry.client;

import edu.chemistry.EduRules;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.block.ChemistryTableBlock;
import edu.chemistry.client.code.CodeBuilderClient;
import edu.chemistry.client.gui.GuiUtil;
import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.entity.NpcEntity;
import edu.chemistry.entity.TripodCameraEntity;
import edu.chemistry.item.AgentSpawnEggItem;
import edu.chemistry.item.BalloonItem;
import edu.chemistry.item.CameraItem;
import edu.chemistry.item.GlowStickItem;
import edu.chemistry.item.IceBombItem;
import edu.chemistry.item.LitState;
import edu.chemistry.item.NpcSpawnEggItem;
import edu.chemistry.item.SimpleUseItem;
import edu.chemistry.item.SparklerItem;
import edu.chemistry.item.SuperFertilizerItem;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiSubtitleOverlay;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBlockSpecial;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemShield;
import net.minecraft.item.ItemSign;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemSnowball;
import net.minecraft.item.ItemSplashPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;

/**
 * Education Edition's control tips, each with the key (or mouse button) it's bound to: on the right, what the buttons
 * do right now (following what you're looking at and holding); on the left, an "H Control Tips" label at the bottom of
 * the screen that opens a panel with the movement and menu keys (and numbers each hotbar slot with its key). They only
 * show in worlds with Education Edition switched on, and can be switched off in the mod's settings (Mods, Config).
 */
public final class ControlTips {
    /** one line: the key, the action's lang key, and whether the key is pressed twice (double-tap jump to fly) */
    public static final class Tip {
        final KeyBinding key;
        final String action;
        final boolean twice;

        Tip(KeyBinding key, String action, boolean twice) {
            this.key = key;
            this.action = action;
            this.twice = twice;
        }

        Tip(KeyBinding key, String action) {
            this(key, action, false);
        }
    }

    private static final int MAX = 5;
    private static final int ROW_H = 17;
    private static final ResourceLocation MOUSE_LEFT = new ResourceLocation("edu", "textures/gui/control_tips/mouse_left.png");
    private static final ResourceLocation MOUSE_RIGHT = new ResourceLocation("edu", "textures/gui/control_tips/mouse_right.png");
    private static final ResourceLocation MOUSE_MIDDLE = new ResourceLocation("edu", "textures/gui/control_tips/mouse_middle.png");
    public static final KeyBinding TOGGLE_KEY = new KeyBinding("key.edu.control_tips", Keyboard.KEY_H, "key.categories.misc");

    // ------------------------------------------------------------------ the setting
    private static boolean enabled = true;
    private static boolean loaded;
    private static boolean panelOpen;

    private static Path configFile() {
        return Minecraft.getMinecraft().gameDir.toPath().resolve("config").resolve("education-edition.properties");
    }

    public static boolean enabled() {
        ensureLoaded();
        return enabled;
    }

    public static void setEnabled(boolean on) {
        ensureLoaded();
        enabled = on;
        save();
    }

    /** reads the saved setting the first time it's needed */
    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(configFile())) {
            p.load(r);
        } catch (IOException ignored) {
            // no file yet: tips stay on, like Bedrock
        }
        enabled = !"false".equals(p.getProperty("controlTips"));
        panelOpen = "true".equals(p.getProperty("controlTipsOpen"));
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("controlTips", Boolean.toString(enabled));
        p.setProperty("controlTipsOpen", Boolean.toString(panelOpen));
        try {
            Files.createDirectories(configFile().getParent());
            try (Writer w = Files.newBufferedWriter(configFile())) {
                p.store(w, "Education Edition client settings");
            }
        } catch (IOException ignored) {
            // the setting just won't be remembered
        }
    }

    // ------------------------------------------------------------------ what to show
    /** right-hand side: what the buttons do with the block or mob you're looking at, and with what you're holding */
    static List<Tip> actions(Minecraft mc, EntityPlayerSP p) {
        List<Tip> tips = new ArrayList<>();
        GameSettings o = mc.gameSettings;
        World world = p.world;
        ItemStack held = p.getHeldItemMainhand();
        boolean creative = p.capabilities.isCreativeMode;
        boolean useShown = false;
        RayTraceResult hit = mc.objectMouseOver;
        Tip attack = null;
        Tip pick = null;
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null) {
            Entity e = hit.entityHit;
            if (e instanceof BalloonEntity) attack = new Tip(o.keyBindAttack, "push");
            else if (e instanceof EntityBoat || e instanceof EntityMinecart) attack = new Tip(o.keyBindAttack, "break");
            else if (e instanceof EntityLivingBase) attack = new Tip(o.keyBindAttack, "attack");
            String use = entityUse(e, held, p);
            if (use != null) {
                tips.add(new Tip(o.keyBindUseItem, use));
                useShown = true;
            }
        } else if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            IBlockState state = world.getBlockState(pos);
            attack = new Tip(o.keyBindAttack, creative ? "break" : "mine");
            String use = p.isSneaking() ? null : blockUse(state);
            if (use == null) use = itemUseOn(held, state, p);
            if (use != null) {
                tips.add(new Tip(o.keyBindUseItem, use));
                useShown = true;
            }
            if (creative) pick = new Tip(o.keyBindPickBlock, "pick_block");
        }
        if (!useShown) {
            String use = itemUse(held, p);
            if (use != null) tips.add(new Tip(o.keyBindUseItem, use));
        }
        if (attack != null) tips.add(attack);
        if (pick != null) tips.add(pick);
        if (!held.isEmpty()) tips.add(new Tip(o.keyBindDrop, "drop"));
        while (tips.size() > MAX) tips.remove(tips.size() - 1);
        return tips;
    }

    /** left-hand panel: moving about and the menus */
    static List<Tip> controls(Minecraft mc, EntityPlayerSP p) {
        GameSettings o = mc.gameSettings;
        List<Tip> tips = new ArrayList<>();
        tips.add(new Tip(o.keyBindForward, "forward"));
        tips.add(new Tip(o.keyBindBack, "back"));
        tips.add(new Tip(o.keyBindLeft, "left"));
        tips.add(new Tip(o.keyBindRight, "right"));
        if (p.isRiding()) {
            tips.add(new Tip(o.keyBindSneak, "dismount"));
        } else if (p.capabilities.isFlying) {
            tips.add(new Tip(o.keyBindJump, "fly_up"));
            tips.add(new Tip(o.keyBindSneak, "fly_down"));
        } else if (p.isInWater()) {
            tips.add(new Tip(o.keyBindJump, "swim_up"));
            tips.add(new Tip(o.keyBindSneak, "swim_down"));
        } else {
            tips.add(new Tip(o.keyBindJump, "jump"));
            if (p.capabilities.allowFlying) tips.add(new Tip(o.keyBindJump, "start_flying", true));
        }
        tips.add(new Tip(o.keyBindInventory, "inventory"));
        tips.add(new Tip(o.keyBindChat, "chat"));
        tips.add(new Tip(CodeBuilderClient.KEY, "code_builder"));
        if (!p.isRiding() && !p.capabilities.isFlying && !p.isInWater()) tips.add(new Tip(o.keyBindSneak, "sneak"));
        tips.add(new Tip(o.keyBindSprint, "sprint"));
        return tips;
    }

    private static String entityUse(Entity e, ItemStack held, EntityPlayerSP p) {
        if (e instanceof NpcEntity) return "talk";
        if (e instanceof TripodCameraEntity) return "take_picture";
        if (e instanceof EntityVillager && !((EntityVillager) e).isChild()) return "trade";
        if (held.getItem() instanceof BalloonItem && (e instanceof EntityLivingBase || e instanceof EntityBoat)) return "tie_balloon";
        if (e instanceof EntityLiving) {
            EntityLiving l = (EntityLiving) e;
            if (l.getLeashed() && l.getLeashHolder() == p) return "unleash";
            if (held.getItem() == Items.LEAD && l.canBeLeashedTo(p)) return "leash";
        }
        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName() && e instanceof EntityLivingBase) return "name";
        if (held.getItem() == Items.SHEARS && e instanceof EntitySheep && !((EntitySheep) e).getSheared() && !((EntitySheep) e).isChild()) return "shear";
        if (held.getItem() == Items.BUCKET && e instanceof EntityCow && !((EntityCow) e).isChild()) return "milk";
        if (e instanceof EntityAnimal && ((EntityAnimal) e).isBreedingItem(held)) return "feed";
        if (e instanceof AbstractHorse || e instanceof EntityBoat || e instanceof EntityMinecart && ((EntityMinecart) e).getType() == EntityMinecart.Type.RIDEABLE) return "ride";
        if (e instanceof EntityItemFrame) return "rotate";
        return null;
    }

    private static String blockUse(IBlockState state) {
        Block b = state.getBlock();
        if (b instanceof ChalkboardBlock) return "write";
        if (b instanceof BlockBed) return "sleep";
        if (b instanceof BlockDoor || b instanceof BlockTrapDoor || b instanceof BlockFenceGate) {
            if (b == Blocks.IRON_DOOR || b == Blocks.IRON_TRAPDOOR) return null;
            for (net.minecraft.block.properties.IProperty<?> prop : state.getPropertyKeys()) {
                if (prop.getName().equals("open")) return Boolean.TRUE.equals(state.getValue(prop)) ? "close" : "open";
            }
            return "open";
        }
        if (b instanceof BlockButton || b instanceof BlockLever) return "use";
        if (b instanceof BlockContainer || b instanceof BlockWorkbench || b instanceof BlockAnvil || b instanceof ChemistryTableBlock) return "open";
        return null;
    }

    private static String itemUseOn(ItemStack held, IBlockState state, EntityPlayerSP p) {
        Item item = held.getItem();
        if (item instanceof CameraItem) return p.isSneaking() ? "close_up" : "set_up_camera";
        if (item instanceof BalloonItem) return BalloonItem.isFenceOrWall(state.getBlock()) ? "tie_balloon" : "release_balloon";
        boolean boneMeal = item == Items.DYE && held.getMetadata() == 15;
        if ((item instanceof SuperFertilizerItem || boneMeal) && state.getBlock() instanceof IGrowable) return "fertilize";
        if (item instanceof ItemMonsterPlacer || item instanceof NpcSpawnEggItem || item instanceof AgentSpawnEggItem) return "spawn";
        if (item == Items.FLINT_AND_STEEL || item == Items.FIRE_CHARGE) return "ignite";
        if (item instanceof ItemHoe && (state.getBlock() == Blocks.GRASS || state.getBlock() == Blocks.DIRT)) return "till";
        if (item instanceof ItemBlock || item instanceof ItemBlockSpecial || item instanceof ItemDoor || item instanceof ItemSign
            || item instanceof ItemSkull || item == Items.REDSTONE || item == Items.STRING) return "place";
        return null;
    }

    private static String itemUse(ItemStack held, EntityPlayerSP p) {
        if (held.isEmpty()) return null;
        Item item = held.getItem();
        if (item instanceof CameraItem) return p.isSneaking() ? "close_up" : "take_picture";
        if (item instanceof SimpleUseItem) return item.getRegistryName().getPath().equals("guide_book") ? "read" : "open";
        if (item == Items.WRITTEN_BOOK) return "read";
        if (item == Items.WRITABLE_BOOK) return "write";
        if (item instanceof GlowStickItem) return LitState.isLit(held) ? null : "shake";
        if (item instanceof SparklerItem) return LitState.isLit(held) ? null : "light";
        if (item instanceof ItemFishingRod) return p.fishEntity != null ? "reel_in" : "cast";
        EnumAction anim = held.getItemUseAction();
        if (anim == EnumAction.EAT) return item instanceof ItemFood && !p.canEat(false) && item != Items.GOLDEN_APPLE && item != Items.CHORUS_FRUIT ? null : "eat";
        if (anim == EnumAction.DRINK) return "drink";
        if (anim == EnumAction.BLOCK || item instanceof ItemShield) return "block";
        if (anim == EnumAction.BOW || item instanceof ItemBow) return "draw_bow";
        if (item instanceof IceBombItem || item instanceof ItemSnowball || item instanceof ItemEgg || item instanceof ItemEnderPearl
            || item instanceof ItemEnderEye || item instanceof ItemSplashPotion || item instanceof ItemLingeringPotion
            || item instanceof ItemExpBottle) return "throw";
        return null;
    }

    // ------------------------------------------------------------------ drawing
    private static final int TEXT = 0xFFFFFF;
    private static String shown = "";
    private static long changedAt;

    public static void tick() {
        while (TOGGLE_KEY.isPressed()) {
            ensureLoaded();
            panelOpen = !panelOpen;
            save();
        }
    }

    public static void render(int screenW, int screenH) {
        ensureLoaded();
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (!enabled || !EduRules.clientEnabled || p == null || mc.gameSettings.hideGUI || mc.currentScreen != null || p.isSpectator()
            || mc.gameSettings.showDebugInfo) {
            shown = "";
            return;
        }
        GlStateManager.enableBlend();
        FontRenderer font = mc.fontRenderer;
        renderActions(font, mc, p, screenW, screenH);
        renderPanel(font, mc, p, screenW, screenH);
        if (panelOpen) renderHotbarKeys(font, mc, screenW, screenH);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderActions(FontRenderer font, Minecraft mc, EntityPlayerSP p, int screenW, int screenH) {
        List<Tip> tips = actions(mc, p);
        StringBuilder sig = new StringBuilder();
        for (Tip t : tips) sig.append(t.action).append(t.key.getKeyCode()).append(';');
        long now = System.currentTimeMillis();
        if (!sig.toString().equals(shown)) {
            shown = sig.toString();
            changedAt = now;
        }
        if (tips.isEmpty()) return;
        float alpha = Math.min(1.0F, (now - changedAt) / 180.0F);
        if (alpha <= 0.02F) return;
        int w = 0;
        for (Tip t : tips) w = Math.max(w, glyphWidth(font, t) + 4 + font.getStringWidth(label(t)) + 2);
        int h = tips.size() * ROW_H - 3;
        int x = screenW - 6 - w;
        int bottom = screenH - 4;
        if (x < screenW / 2 + 91 + 29 + 4) bottom = screenH - 22 - 4;
        bottom = Math.min(bottom, captionsTop(mc, screenH) - 3);
        int top = Math.max(4, bottom - h);
        for (int i = 0; i < tips.size(); i++) row(font, tips.get(i), x, top + i * ROW_H, alpha);
    }

    private static void renderPanel(FontRenderer font, Minecraft mc, EntityPlayerSP p, int screenW, int screenH) {
        Tip toggle = new Tip(TOGGLE_KEY, "control_tips");
        int x = 6;
        int labelW = glyphWidth(font, toggle) + 4 + font.getStringWidth(label(toggle)) + 2;
        int labelY = x + labelW > screenW / 2 - 91 - 29 - 4 ? screenH - 22 - 18 : screenH - 18;
        List<Tip> tips = panelOpen ? controls(mc, p) : Collections.<Tip>emptyList();
        int pad = 5;
        int rowH = ROW_H;
        if (panelOpen) {
            int room = labelY - 7 - 2 - pad * 2 + 3;
            if (tips.size() * rowH > room) rowH = Math.max(15, room / tips.size());
        }
        row(font, toggle, x, labelY, 1.0F);
        if (!panelOpen) return;
        int w = 0;
        for (Tip t : tips) w = Math.max(w, glyphWidth(font, t) + 4 + font.getStringWidth(label(t)) + 2);
        int panelW = w + pad * 2;
        int panelH = tips.size() * rowH + pad * 2 - 3;
        int panelBottom = labelY - 7;
        int panelTop = Math.max(2, panelBottom - panelH);
        int rim = 0xFF8B8B8B;
        int bg = 0x88000000;
        GuiUtil.fill(x + 1, panelTop + 1, x + panelW - 1, panelBottom - 1, bg);
        GuiUtil.fill(x + 1, panelTop, x + panelW - 1, panelTop + 1, rim);
        GuiUtil.fill(x + 1, panelBottom - 1, x + panelW - 1, panelBottom, rim);
        GuiUtil.fill(x, panelTop + 1, x + 1, panelBottom - 1, rim);
        GuiUtil.fill(x + panelW - 1, panelTop + 1, x + panelW, panelBottom - 1, rim);
        for (int i = 0; i < 4; i++) {
            GuiUtil.fill(x + 6 + i, panelBottom + i, x + 14 - i, panelBottom + i + 1, i == 3 ? rim : bg);
            GuiUtil.fill(x + 5 + i, panelBottom + i, x + 6 + i, panelBottom + i + 1, rim);
            GuiUtil.fill(x + 14 - i, panelBottom + i, x + 15 - i, panelBottom + i + 1, rim);
        }
        for (int i = 0; i < tips.size(); i++) row(font, tips.get(i), x + pad, panelTop + pad + i * rowH, 1.0F);
    }

    /** each hotbar slot's number key, in its top left corner */
    private static void renderHotbarKeys(FontRenderer font, Minecraft mc, int screenW, int screenH) {
        KeyBinding[] slots = mc.gameSettings.keyBindsHotbar;
        int left = screenW / 2 - 91;
        for (int i = 0; i < 9 && i < slots.length; i++) {
            if (slots[i].getKeyCode() == 0) continue;
            String k = keyLabel(new Tip(slots[i], "")).toUpperCase(Locale.ROOT);
            int x = left + i * 20 + 1;
            int y = screenH - 22 + 1;
            GuiUtil.fill(x, y, x + font.getStringWidth(k) + 2, y + 9, 0xB0000000);
            font.drawString(k, x + 1, y + 1, 0xFFFFFF);
        }
    }

    private static Field subtitleOverlay;
    private static Field subtitles;

    /** where the closed captions' box starts, or the bottom of the screen when they're off or quiet */
    private static int captionsTop(Minecraft mc, int screenH) {
        if (!mc.gameSettings.showSubtitles) return screenH;
        try {
            if (subtitleOverlay == null) {
                subtitleOverlay = field(GuiIngame.class, "field_184049_t", "overlaySubtitle");
                subtitles = field(GuiSubtitleOverlay.class, "field_184070_f", "subtitles");
            }
            Object overlay = subtitleOverlay.get(mc.ingameGUI);
            int lines = ((List<?>) subtitles.get(overlay)).size();
            if (lines <= 0) return screenH;
            return screenH - 31 - lines * 10;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return screenH;
        }
    }

    static Field field(Class<?> type, String srg, String mcp) throws NoSuchFieldException {
        for (String n : new String[] {srg, mcp}) {
            try {
                Field f = type.getDeclaredField(n);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // try the other name
            }
        }
        throw new NoSuchFieldException(mcp);
    }

    private static String label(Tip t) {
        return I18n.format("controltips.edu." + t.action);
    }

    /** one tip: the key cap or mouse, then its action on a dark strip */
    private static void row(FontRenderer font, Tip t, int x, int y, float alpha) {
        int glyphW = glyphWidth(font, t);
        drawGlyph(font, t, x, y, alpha);
        String label = label(t);
        int lx = x + glyphW + 4;
        GuiUtil.fill(lx - 1, y + 2, lx + font.getStringWidth(label) + 1, y + 12, argb((int) (0x99 * alpha), 0x000000));
        font.drawString(label, lx, y + 3, argb(Math.max(5, (int) (255 * alpha)), TEXT));
    }

    private static int argb(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | rgb;
    }

    private static ResourceLocation mouseIcon(Tip t) {
        int k = t.key.getKeyCode();
        if (k == -100) return MOUSE_LEFT;
        if (k == -99) return MOUSE_RIGHT;
        if (k == -98) return MOUSE_MIDDLE;
        return null;
    }

    private static String keyLabel(Tip t) {
        String s = t.key.getKeyCode() == 0 ? "?" : t.key.getDisplayName();
        if (s.startsWith("L") && s.length() > 1 && Character.isUpperCase(s.charAt(1)) && !s.equals("LEFT")) s = s.substring(1);
        if (s.startsWith("R") && s.length() > 1 && Character.isUpperCase(s.charAt(1)) && !s.equals("RIGHT") && !s.equals("RETURN")) s = s.substring(1);
        if (s.equals("CONTROL")) s = "Ctrl";
        if (s.equals("MENU")) s = "Alt";
        s = s.toUpperCase(Locale.ROOT);
        return t.twice ? s + "x2" : s;
    }

    private static int glyphWidth(FontRenderer font, Tip t) {
        return mouseIcon(t) != null ? 10 : Math.max(14, font.getStringWidth(keyLabel(t)) + 7);
    }

    /** a grey key cap (light top, darker front edge, dark rim) with the key's name, or the mouse with its button lit */
    private static void drawGlyph(FontRenderer font, Tip t, int x, int y, float alpha) {
        ResourceLocation icon = mouseIcon(t);
        if (icon != null) {
            GuiUtil.bind(icon);
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
            net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 10, 14, 10, 14);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            return;
        }
        String label = keyLabel(t);
        int w = glyphWidth(font, t);
        int h = 14;
        int a = (int) (255 * alpha);
        GuiUtil.fill(x + 1, y, x + w - 1, y + h, argb(a, 0x2E2E2E));
        GuiUtil.fill(x, y + 1, x + w, y + h - 1, argb(a, 0x2E2E2E));
        GuiUtil.fill(x + 1, y + 1, x + w - 1, y + h - 4, argb(a, 0xC6C6C6));
        GuiUtil.fill(x + 1, y + h - 4, x + w - 1, y + h - 1, argb(a, 0x8A8A8A));
        GuiUtil.fill(x + 1, y + 1, x + w - 1, y + 2, argb(a, 0xE8E8E8));
        GuiUtil.fill(x + 1, y + 1, x + 2, y + h - 4, argb(a, 0xE8E8E8));
        font.drawString(label, x + 3, y + 2, argb(Math.max(5, a), 0x3A3A3A));
    }

    private ControlTips() {
    }
}
