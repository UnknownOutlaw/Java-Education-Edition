package edu.chemistry.gametest;

import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.menu.CompoundCreatorMenu;
import edu.chemistry.menu.ElementConstructorMenu;
import edu.chemistry.menu.LabTableMenu;
import edu.chemistry.menu.MaterialReducerMenu;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduEntities;
import edu.chemistry.registry.EduItems;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Plays through the mod on a 1.20.1 server: every block placed, kept and broken, every entity spawned and saved, the
 * four chemistry machines used, and a balloon tied to a fence and reloaded. Never part of the released jar.
 */
public class EduPlayTests implements FabricGameTest {
    private static void educationOn(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "gamerule edu:education_features true");
        if (!edu.chemistry.EduRules.enabled(helper.getLevel())) throw new GameTestAssertException("the education gamerule didn't turn on");
    }

    /** somewhere away from the test's own little structure, where nothing else is */
    private static BlockPos area(GameTestHelper helper, int index) {
        return helper.absolutePos(BlockPos.ZERO).offset(20 + (index % 3) * 40, 10, 20 + (index / 3) * 40); // within loaded chunks
    }

    private static void fail(List<String> problems) {
        if (!problems.isEmpty()) {
            String all = String.join("; ", problems);
            System.out.println("EDU-PLAY FAIL " + all);
            throw new GameTestAssertException(all.length() > 900 ? all.substring(0, 900) + "..." : all);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void everyBlock(GameTestHelper helper) {
        educationOn(helper);
        ServerLevel level = helper.getLevel();
        BlockPos base = area(helper, 0);
        List<BlockPos> placed = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        int i = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("edu")) continue;
            BlockPos pos = base.offset((i % 16) * 2, 0, (i / 16) * 2);
            i++;
            level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
            BlockState state = block.defaultBlockState();
            if (!state.canSurvive(level, pos)) continue; // wall torches: they need a wall
            try {
                level.setBlock(pos, state, 3);
                placed.add(pos);
            } catch (Throwable t) {
                problems.add("placing " + block + ": " + t);
            }
        }
        System.out.println("EDU-PLAY placed " + placed.size() + " of " + i + " blocks");
        helper.runAfterDelay(40, () -> {
            for (BlockPos pos : placed) {
                BlockState state = level.getBlockState(pos);
                String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                if (!name.startsWith("edu:")) {
                    problems.add("block at " + pos + " turned into " + name);
                    continue;
                }
                BlockEntity be = level.getBlockEntity(pos);
                if (be != null) {
                    try {
                        CompoundTag tag = be.saveWithFullMetadata();
                        if (BlockEntity.loadStatic(pos, state, tag) == null) problems.add(name + " block entity didn't load back");
                        be.getUpdateTag();
                    } catch (Throwable t) {
                        problems.add(name + " block entity save/load: " + t);
                    }
                }
                try {
                    level.destroyBlock(pos, true);
                } catch (Throwable t) {
                    problems.add("breaking " + name + ": " + t);
                }
            }
            fail(problems);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void everyEntity(GameTestHelper helper) {
        educationOn(helper);
        ServerLevel level = helper.getLevel();
        BlockPos base = area(helper, 1);
        List<String> problems = new ArrayList<>();
        List<Entity> spawned = new ArrayList<>();
        int i = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("edu")) continue;
            BlockPos pos = base.offset(i * 4, 0, 0);
            i++;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlock(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
            try {
                Entity e = type.create(level);
                if (e == null) {
                    problems.add(type + " didn't create");
                    continue;
                }
                e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                level.addFreshEntity(e);
                spawned.add(e);
            } catch (Throwable t) {
                problems.add("spawning " + type + ": " + t);
            }
        }
        helper.runAfterDelay(60, () -> {
            for (Entity e : spawned) {
                String name = EntityType.getKey(e.getType()).toString();
                System.out.println("EDU-PLAY " + name + " after 60 ticks: " + (e.isRemoved() ? "removed (" + e.getRemovalReason() + ")" : "alive at " + e.blockPosition()));
                try {
                    CompoundTag tag = new CompoundTag();
                    e.saveWithoutId(tag);
                    Entity copy = e.getType().create(level);
                    copy.load(tag);
                    CompoundTag again = new CompoundTag();
                    copy.saveWithoutId(again);
                } catch (Throwable t) {
                    problems.add(name + " save/load: " + t);
                }
                if (!e.isRemoved()) e.discard();
            }
            fail(problems);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void compoundCreatorAndReducer(GameTestHelper helper) {
        educationOn(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = area(helper, 2);
        helper.getLevel().setBlock(pos, EduBlocks.COMPOUND_CREATOR.defaultBlockState(), 3);
        CompoundCreatorMenu creator = new CompoundCreatorMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), pos));
        creator.getSlot(1).set(new ItemStack(EduItems.ELEMENTS[1], 2));
        creator.getSlot(2).set(new ItemStack(EduItems.ELEMENTS[8], 1));
        ItemStack water = creator.getSlot(0).getItem().copy();
        System.out.println("EDU-PLAY 2 H + 1 O makes " + water);
        if (water.isEmpty()) throw new GameTestAssertException("2 hydrogen + 1 oxygen made nothing");
        creator.quickMoveStack(player, 0);
        if (!player.getInventory().contains(water)) throw new GameTestAssertException("the compound didn't reach the inventory");
        if (!creator.getSlot(1).getItem().isEmpty()) throw new GameTestAssertException("the elements weren't used up");

        MaterialReducerMenu reducer = new MaterialReducerMenu(2, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), pos));
        reducer.getSlot(0).set(new ItemStack(water.getItem()));
        List<String> outputs = new ArrayList<>();
        for (int s = 1; s <= 9; s++) if (!reducer.getSlot(s).getItem().isEmpty()) outputs.add(reducer.getSlot(s).getItem().toString());
        System.out.println("EDU-PLAY reducing " + water.getItem() + " gives " + outputs);
        if (outputs.isEmpty()) throw new GameTestAssertException("the reducer gave nothing for " + water.getItem());
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void elementConstructor(GameTestHelper helper) {
        educationOn(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ElementConstructorMenu menu = new ElementConstructorMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        menu.clickMenuButton(player, ElementConstructorMenu.buttonId(ElementConstructorMenu.PROTONS, 6));
        menu.clickMenuButton(player, ElementConstructorMenu.buttonId(ElementConstructorMenu.NEUTRONS, 6));
        menu.clickMenuButton(player, ElementConstructorMenu.buttonId(ElementConstructorMenu.ELECTRONS, 6));
        ItemStack out = menu.getSlot(0).getItem();
        System.out.println("EDU-PLAY 6p 6n 6e makes " + out);
        if (!out.is(EduItems.ELEMENTS[6])) throw new GameTestAssertException("6 protons, neutrons and electrons made " + out + ", not carbon");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void labTableAntidote(GameTestHelper helper) {
        educationOn(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ServerLevel level = helper.getLevel();
        BlockPos pos = area(helper, 3);
        level.setBlock(pos, EduBlocks.LAB_TABLE.defaultBlockState(), 3);
        LabTableMenu menu = new LabTableMenu(1, player.getInventory(), ContainerLevelAccess.create(level, pos));
        menu.getSlot(0).set(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD));
        menu.getSlot(1).set(new ItemStack(EduItems.ELEMENTS[47]));
        boolean clicked = menu.clickMenuButton(player, LabTableMenu.BUTTON_COMBINE);
        System.out.println("EDU-PLAY lab combine clicked=" + clicked + " grid after: " + menu.getSlot(0).getItem() + ", " + menu.getSlot(1).getItem());
        helper.runAfterDelay(5, () -> {
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
            System.out.println("EDU-PLAY lab table gave " + drops.stream().map(d -> d.getItem().toString()).toList());
            if (drops.stream().noneMatch(d -> d.getItem().is(EduItems.ANTIDOTE))) throw new GameTestAssertException("awkward potion + silver didn't make an antidote");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void machinesOpen(GameTestHelper helper) {
        educationOn(helper);
        ServerLevel level = helper.getLevel();
        BlockPos base = area(helper, 4);
        List<String> problems = new ArrayList<>();
        Block[] machines = {EduBlocks.COMPOUND_CREATOR, EduBlocks.ELEMENT_CONSTRUCTOR, EduBlocks.LAB_TABLE, EduBlocks.MATERIAL_REDUCER};
        for (int i = 0; i < machines.length; i++) {
            BlockPos pos = base.offset(i * 3, 0, 0);
            level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(pos, machines[i].defaultBlockState(), 3);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);
            BlockState state = level.getBlockState(pos);
            state.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
            String menu = player.containerMenu == player.inventoryMenu ? "none" : player.containerMenu.getClass().getSimpleName();
            System.out.println("EDU-PLAY using " + machines[i] + " opens " + menu);
            if (player.containerMenu == player.inventoryMenu) problems.add(machines[i] + " didn't open");
            else if (!player.containerMenu.stillValid(player)) problems.add(machines[i] + "'s menu closes at once");
        }
        fail(problems);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void balloonOnFence(GameTestHelper helper) {
        educationOn(helper);
        ServerLevel level = helper.getLevel();
        BlockPos fence = helper.absolutePos(new BlockPos(2, 1, 2)); // inside the test's own space, where entities tick
        level.setBlock(fence, Blocks.OAK_FENCE.defaultBlockState(), 3);
        LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(level, fence);
        BalloonEntity balloon = EduEntities.BALLOON.create(level);
        balloon.moveTo(fence.getX() + 0.5, fence.getY() + 2, fence.getZ() + 0.5, 0, 0);
        level.addFreshEntity(balloon);
        balloon.setLeashedTo(knot, true);
        if (!balloon.isLeashed() || balloon.getLeashHolder() != knot) throw new GameTestAssertException("the balloon didn't tie to the fence");
        CompoundTag tag = new CompoundTag();
        balloon.saveWithoutId(tag);
        System.out.println("EDU-PLAY balloon leash saved as " + tag.get("Leash"));
        // the chunk unloading, as when a player walks away: the balloon stays tied
        balloon.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        if (knot.isRemoved()) throw new GameTestAssertException("unloading the balloon took the fence knot away");
        BalloonEntity reloaded = EduEntities.BALLOON.create(level);
        reloaded.load(tag);
        reloaded.setUUID(java.util.UUID.randomUUID());
        level.addFreshEntity(reloaded);
        for (int t = 1; t < 10; t += 2) {
            int at = t;
            helper.runAfterDelay(t, () -> {
                CompoundTag now = new CompoundTag();
                reloaded.saveWithoutId(now);
                System.out.println("EDU-PLAY tick " + at + " removed=" + reloaded.isRemoved() + " age=" + reloaded.tickCount + " pos=" + reloaded.position()
                    + " leash=" + now.get("Leash") + " knotAlive=" + !knot.isRemoved() + " fence=" + level.getBlockState(fence));
            });
        }
        helper.runAfterDelay(10, () -> {
            System.out.println("EDU-PLAY reloaded balloon leashed=" + reloaded.isLeashed() + " holder=" + reloaded.getLeashHolder());
            if (!reloaded.isLeashed()) throw new GameTestAssertException("the balloon came untied after reloading");
            reloaded.discard();
            helper.succeed();
        });
    }
}
