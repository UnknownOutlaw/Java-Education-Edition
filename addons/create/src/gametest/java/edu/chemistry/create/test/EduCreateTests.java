package edu.chemistry.create.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import edu.chemistry.create.EduCreate;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Checks the addon's recipes load, and runs real Create machines on them. */
@GameTestHolder(EduCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EduCreateTests {
    private static Item item(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) throw new IllegalStateException("No item " + id + ": is Education Edition loaded?");
        return item;
    }

    /** Every recipe file the addon ships was read: none of them failed to parse or validate. */
    @GameTest(template = "empty")
    public static void allRecipesLoad(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        long files = server.getResourceManager()
            .listResources("recipe", id -> id.getNamespace().equals(EduCreate.MOD_ID) && id.getPath().endsWith(".json"))
            .size();
        long loaded = server.getRecipeManager().getRecipes().stream()
            .filter(r -> r.id().getNamespace().equals(EduCreate.MOD_ID))
            .count();
        helper.assertTrue(files > 200, "expected the addon's recipe files, found " + files);
        helper.assertTrue(loaded == files, loaded + " of " + files + " recipes loaded");
        helper.succeed();
    }

    /** Dirt goes through the crushing wheels into its elements; gravel still makes only what Create makes of it. */
    @GameTest(template = "empty")
    public static void crushingRecipes(GameTestHelper helper) {
        var level = helper.getLevel();
        RecipeType<Recipe<SingleRecipeInput>> crushing = AllRecipeTypes.CRUSHING.getType();
        var dirt = level.getRecipeManager().getRecipeFor(crushing, new SingleRecipeInput(new ItemStack(Items.DIRT)), level);
        helper.assertTrue(dirt.isPresent() && dirt.get().id().getNamespace().equals(EduCreate.MOD_ID), "no crushing recipe for dirt");
        var results = ((ProcessingRecipe<?, ?>) dirt.get().value()).getRollableResults();
        helper.assertTrue(results.size() == 7, "dirt should give 7 outputs, gives " + results.size());
        helper.assertTrue(results.stream().anyMatch(o -> o.getStack().is(item("edu:element_8"))), "dirt should give oxygen");

        List<RecipeHolder<Recipe<SingleRecipeInput>>> gravel = level.getRecipeManager().getAllRecipesFor(crushing).stream()
            .filter(r -> r.value().matches(new SingleRecipeInput(new ItemStack(Items.GRAVEL)), level))
            .toList();
        helper.assertTrue(!gravel.isEmpty() && gravel.stream().allMatch(r -> r.id().getNamespace().equals("create")),
            "gravel crushing should be Create's alone: " + gravel.stream().map(RecipeHolder::id).toList());
        helper.succeed();
    }

    /** A Mechanical Mixer over a basin turns 2 hydrogen and 1 oxygen into water, like the Compound Creator. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void mixerMakesWater(GameTestHelper helper) {
        BlockPos basin = mixerOverBasin(helper, 1);
        mix(helper, basin, item("edu:water"), new ItemStack(item("edu:element_1"), 2), new ItemStack(item("edu:element_8"), 1));
    }

    /** Control: the same rig makes Create's own andesite alloy. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void rigMakesAndesiteAlloy(GameTestHelper helper) {
        BlockPos basin = mixerOverBasin(helper, 1);
        mix(helper, basin, item("create:andesite_alloy"), new ItemStack(Items.ANDESITE), new ItemStack(Items.IRON_NUGGET));
    }

    /** A heated mixer runs Lab Table reactions: 4 sodium acetate make an ice bomb. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void heatedMixerMakesIceBomb(GameTestHelper helper) throws ReflectiveOperationException {
        BlockPos burner = new BlockPos(2, 1, 2);
        helper.setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL,
            BlazeBurnerBlock.HeatLevel.SMOULDERING));
        // feed it a coal block, the way a player or a funnel would (that method isn't public)
        BlazeBurnerBlockEntity be = (BlazeBurnerBlockEntity) helper.getBlockEntity(burner);
        Method fuel = BlazeBurnerBlockEntity.class.getDeclaredMethod("tryUpdateFuel", ItemStack.class, boolean.class, boolean.class);
        fuel.setAccessible(true);
        helper.assertTrue((boolean) fuel.invoke(be, new ItemStack(Items.COAL_BLOCK), false, false), "the burner took no fuel");

        BlockPos basin = mixerOverBasin(helper, 2);
        mix(helper, basin, item("edu:ice_bomb"), new ItemStack(item("edu:sodium_acetate"), 4));
    }

    /**
     * Basin at height y and the mixer two blocks above it. The mixer is a cog with no shaft, so a cogwheel beside it
     * turns it, and a creative motor on top of the cogwheel drives that at 64 RPM.
     */
    private static BlockPos mixerOverBasin(GameTestHelper helper, int y) {
        BlockPos basin = new BlockPos(2, y, 2);
        BlockPos mixer = basin.above(2);
        helper.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        helper.setBlock(mixer, AllBlocks.MECHANICAL_MIXER.getDefaultState());
        helper.setBlock(mixer.east(), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Y));
        BlockState motor = AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.DOWN);
        helper.setBlock(mixer.east().above(), motor);
        // the creative motor starts at 16 RPM, below what the mixer needs
        ((CreativeMotorBlockEntity) helper.getBlockEntity(mixer.east().above())).generatedSpeed.setValue(64);
        return basin;
    }

    private static void insert(GameTestHelper helper, BlockPos basin, ItemStack stack) {
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(basin), Direction.UP);
        helper.assertTrue(items != null, "the basin has no item handler");
        ItemStack left = ItemHandlerHelper.insertItem(items, stack, false);
        helper.assertTrue(left.isEmpty(), "the basin didn't take " + stack);
    }

    /**
     * Once the mixer is turning, puts the items in the basin (the mixer looks for a recipe when the basin's contents
     * change, as they do when a funnel or chute fills it), then waits for the result.
     */
    private static void mix(GameTestHelper helper, BlockPos basin, Item expected, ItemStack... inputs) {
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(mixer(helper, basin).getSpeed() != 0, "the mixer isn't turning"))
            .thenExecute(() -> {
                for (ItemStack stack : inputs) insert(helper, basin, stack.copy());
            })
            .thenWaitUntil(() -> {
                var out = ((BasinBlockEntity) helper.getBlockEntity(basin)).getOutputInventory();
                for (int i = 0; i < out.getSlots(); i++) {
                    if (out.getStackInSlot(i).is(expected)) return;
                }
                helper.fail("no " + BuiltInRegistries.ITEM.getKey(expected) + " in the basin after " + helper.getTick()
                    + " ticks (mixer at " + mixer(helper, basin).getSpeed() + " RPM, fulfilled " + mixer(helper, basin).isSpeedRequirementFulfilled() + ", overstressed " + mixer(helper, basin).isOverStressed() + ", running "
                    + ((com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity) mixer(helper, basin)).running
                    + ", matches " + helper.getLevel().getRecipeManager().getAllRecipesFor(AllRecipeTypes.MIXING.getType()).stream()
                        .filter(r -> com.simibubi.create.content.processing.basin.BasinRecipe.match(
                            (BasinBlockEntity) helper.getBlockEntity(basin), r.value()))
                        .map(r -> r.id().toString()).toList()
                    + ", inputs " + ((BasinBlockEntity) helper.getBlockEntity(basin)).getInputInventory().getStackInSlot(0)
                    + " / " + ((BasinBlockEntity) helper.getBlockEntity(basin)).getInputInventory().getStackInSlot(1) + ")");
            })
            .thenSucceed();
    }

    private static KineticBlockEntity mixer(GameTestHelper helper, BlockPos basin) {
        return (KineticBlockEntity) helper.getBlockEntity(basin.above(2));
    }

    private EduCreateTests() {
    }
}
