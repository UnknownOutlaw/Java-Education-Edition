package edu.chemistry.tour;

import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.entity.NpcEntity;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduEntities;
import edu.chemistry.registry.EduItems;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Only with -Dedu.screentour: makes a flat creative world, sets out the mod's blocks and entities, opens each of its
 * screens, saves a screenshot of each (screenshots/edu_*.png) and quits. Never part of the released jar.
 */
public class ScreenTour {
    private final List<Runnable> steps = new ArrayList<>();
    private boolean started;
    private int wait = -1;
    private int npcId = -1;
    private BlockPos origin;

    public static boolean enabled() {
        return Boolean.getBoolean("edu.screentour");
    }

    /** call at the end of every client tick */
    public void tick(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (!this.started && (mc.screen instanceof TitleScreen || mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen)) {
            this.started = true;
            Path world = mc.gameDirectory.toPath().resolve("saves").resolve("edu_tour");
            deleteTree(world);
            mc.createWorldOpenFlows().createFreshLevel("edu_tour",
                new LevelSettings("edu_tour", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(1L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            this.plan(mc);
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        if (this.wait < 0) {
            this.wait = 60; // let the world settle
            return;
        }
        if (--this.wait > 0) return;
        if (this.steps.isEmpty()) {
            mc.stop();
            return;
        }
        Runnable step = this.steps.remove(0);
        try {
            step.run();
        } catch (Throwable t) {
            System.out.println("EDU-TOUR step failed: " + t);
            t.printStackTrace(System.out);
        }
        this.wait = 30;
    }

    private void onServer(Minecraft mc, Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "edu_" + name + ".png", mc.getMainRenderTarget(), message -> { });
        System.out.println("EDU-TOUR shot " + name + " screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
    }

    private void plan(Minecraft mc) {
        // the scene: the player faces south over a row of the mod's blocks, entities behind them
        this.steps.add(() -> this.onServer(mc, player -> {
            ServerLevel level = player.serverLevel();
            level.getServer().getGameRules().getRule(edu.chemistry.EduRules.EDUCATION_FEATURES).set(true, level.getServer());
            level.setDayTime(6000);
            this.origin = player.blockPosition();
            BlockPos o = this.origin;
            player.teleportTo(level, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0.0F, 25.0F);
            Block[] row = {EduBlocks.COMPOUND_CREATOR, EduBlocks.ELEMENT_CONSTRUCTOR, EduBlocks.LAB_TABLE, EduBlocks.MATERIAL_REDUCER,
                EduBlocks.HEAT_BLOCK, EduBlocks.UNDERWATER_TNT, EduBlocks.HARD_GLASS, EduBlocks.ALLOW, EduBlocks.DENY, EduBlocks.ELEMENTS[1],
                EduBlocks.ELEMENTS[26], EduBlocks.ELEMENTS[79]};
            for (int i = 0; i < row.length; i++) level.setBlock(o.offset(i - row.length / 2, 0, 4), row[i].defaultBlockState(), 3);
            int t = 0;
            for (Block[] torch : EduBlocks.COLORED_TORCHES.values()) level.setBlock(o.offset(t++ * 2 - 3, 0, 3), torch[0].defaultBlockState(), 3);
            level.setBlock(o.offset(0, 0, 6), EduBlocks.SLATE.defaultBlockState(), 3);
            BlockPos fence = o.offset(-3, 0, 6);
            level.setBlock(fence, Blocks.OAK_FENCE.defaultBlockState(), 3);
            BalloonEntity balloon = EduEntities.BALLOON.create(level);
            balloon.setColor(DyeColor.RED);
            balloon.moveTo(fence.getX() + 0.5, fence.getY() + 2.5, fence.getZ() + 0.5, 0, 0);
            level.addFreshEntity(balloon);
            balloon.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, fence), true);
            NpcEntity npc = EduEntities.NPC.create(level);
            npc.moveTo(o.getX() + 3.5, o.getY(), o.getZ() + 6.5, 180, 0);
            level.addFreshEntity(npc);
            this.npcId = npc.getId();
            var agent = EduEntities.AGENT.create(level);
            agent.moveTo(o.getX() + 5.5, o.getY(), o.getZ() + 6.5, 180, 0);
            level.addFreshEntity(agent);
            var inv = player.getInventory();
            inv.setItem(0, new ItemStack(EduItems.GUIDE_BOOK));
            inv.setItem(1, new ItemStack(EduItems.CAMERA));
            inv.setItem(2, new ItemStack(EduItems.BALLOONS.get(DyeColor.BLUE)));
            inv.setItem(3, new ItemStack(EduItems.GLOW_STICKS.get(DyeColor.GREEN)));
            inv.setItem(4, new ItemStack(EduItems.ELEMENTS[8], 12));
            inv.setItem(5, new ItemStack(EduItems.compound("water")));
            inv.setItem(6, new ItemStack(EduItems.ANTIDOTE));
            inv.setItem(7, new ItemStack(EduItems.ICE_BOMB));
            inv.setItem(8, new ItemStack(EduItems.PORTFOLIO));
        }));
        this.steps.add(() -> System.out.println("EDU-TOUR education features reached the client: " + edu.chemistry.EduRules.clientEnabled));
        this.steps.add(() -> shot(mc, "world"));
        // the four machines, opened the way a player opens them
        Block[] machines = {EduBlocks.COMPOUND_CREATOR, EduBlocks.ELEMENT_CONSTRUCTOR, EduBlocks.LAB_TABLE, EduBlocks.MATERIAL_REDUCER};
        for (int i = 0; i < machines.length; i++) {
            int index = i;
            this.steps.add(() -> this.onServer(mc, player -> {
                BlockPos pos = this.origin.offset(index - 6, 0, 4);
                player.serverLevel().getBlockState(pos).use(player.serverLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            }));
            this.steps.add(() -> shot(mc, "machine_" + index));
            this.steps.add(() -> mc.player.closeContainer());
        }
        this.steps.add(() -> mc.setScreen(new edu.chemistry.client.GuideBookScreen()));
        this.steps.add(() -> shot(mc, "guide_book"));
        this.steps.add(() -> mc.setScreen(new edu.chemistry.client.photo.PortfolioScreen()));
        this.steps.add(() -> shot(mc, "portfolio"));
        this.steps.add(() -> mc.setScreen(new edu.chemistry.client.ChalkboardScreen(this.origin.offset(0, 0, 6))));
        this.steps.add(() -> shot(mc, "chalkboard"));
        this.steps.add(() -> mc.setScreen(new edu.chemistry.client.NpcDialogScreen((NpcEntity) mc.level.getEntity(this.npcId))));
        this.steps.add(() -> shot(mc, "npc_dialog"));
        this.steps.add(() -> mc.setScreen(new edu.chemistry.client.NpcEditScreen((NpcEntity) mc.level.getEntity(this.npcId))));
        this.steps.add(() -> shot(mc, "npc_edit"));
        this.steps.add(() -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true)));
        this.steps.add(() -> shot(mc, "creative"));
        // the mod's own tab (only for the tour, which runs in a dev game with Mojang's names)
        this.steps.add(() -> {
            try {
                // Fabric API pages the tabs (1.20.1's Fabric API: fabric_nextPage on the screen): turn to the tab's page first
                net.minecraft.world.item.CreativeModeTab tab = edu.chemistry.registry.EduTabs.CHEMISTRY;
                for (java.lang.reflect.Method m : mc.screen.getClass().getMethods()) {
                    if (m.getName().equals("fabric_nextPage") && m.getParameterCount() == 0) {
                        for (Class<?> c : tab.getClass().getInterfaces()) {
                            for (java.lang.reflect.Method pm : c.getMethods()) {
                                if (pm.getName().equals("getPage") && pm.getParameterCount() == 0) {
                                    int page = (Integer) pm.invoke(tab);
                                    for (int k = 0; k < page; k++) m.invoke(mc.screen);
                                    System.out.println("EDU-TOUR tab is on page " + page);
                                }
                            }
                        }
                    }
                }
                java.lang.reflect.Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                select.setAccessible(true);
                select.invoke(mc.screen, edu.chemistry.registry.EduTabs.CHEMISTRY);
                System.out.println("EDU-TOUR tab icon=" + edu.chemistry.registry.EduTabs.CHEMISTRY.getIconItem() + " items=" + edu.chemistry.registry.EduTabs.CHEMISTRY.getDisplayItems().size()
                    + " first=" + edu.chemistry.registry.EduTabs.CATEGORIES.get(0).items().get().get(0) + " lab=" + edu.chemistry.registry.EduTabs.CATEGORIES.get(1).items().get());
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        });
        this.steps.add(() -> shot(mc, "creative_edu"));
        this.steps.add(() -> mc.setScreen(null));
        this.steps.add(() -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        this.steps.add(() -> shot(mc, "inventory"));
        this.steps.add(() -> mc.setScreen(null));
        this.steps.add(() -> shot(mc, "hud"));
        // what's held in first person: a vanilla stick to compare, then the mod's items
        this.steps.add(() -> mc.player.getInventory().setItem(7, new ItemStack(net.minecraft.world.item.Items.STICK)));
        int[] held = {7, 3};
        for (int slot : held) {
            this.steps.add(() -> mc.player.getInventory().selected = slot);
            this.steps.add(() -> shot(mc, "held_" + slot));
        }
    }

    private static void deleteTree(Path dir) {
        if (!Files.exists(dir)) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
