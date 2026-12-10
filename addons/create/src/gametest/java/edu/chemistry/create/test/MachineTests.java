package edu.chemistry.create.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import edu.chemistry.create.EduCreate;
import edu.chemistry.create.machine.ChemistryMachineBlockEntity;
import edu.chemistry.create.machine.MechanicalCompounderBlockEntity;
import edu.chemistry.create.registry.EduCreateBlocks;
import edu.chemistry.data.Chemistry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Runs the Mechanical Reducer and Mechanical Compounder, turned by a creative motor, the way funnels would feed them. */
@GameTestHolder(EduCreate.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineTests {
    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** The machine with a creative motor under it, turning it through its shaft at 64 RPM. */
    private static void place(GameTestHelper helper, BlockState machine) {
        helper.setBlock(MACHINE, machine);
        helper.setBlock(MACHINE.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP));
        ((CreativeMotorBlockEntity) helper.getBlockEntity(MACHINE.below())).generatedSpeed.setValue(64);
    }

    /** The machine's inventory as a funnel, chute or hopper on this side of it sees it. */
    private static IItemHandler items(GameTestHelper helper, Direction side) {
        IItemHandler inv = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MACHINE), side);
        helper.assertTrue(inv != null, "the machine has no item handler");
        return inv;
    }

    /** What a funnel on that side would manage to put in; returns what didn't go in. */
    private static ItemStack insert(GameTestHelper helper, Direction side, ItemStack stack) {
        return ItemHandlerHelper.insertItem(items(helper, side), stack, false);
    }

    /** From the top, which the Compounder takes things in from. */
    private static ItemStack insert(GameTestHelper helper, ItemStack stack) {
        return insert(helper, Direction.UP, stack);
    }

    private static Map<Item, Integer> outputs(GameTestHelper helper) {
        ChemistryMachineBlockEntity be = (ChemistryMachineBlockEntity) helper.getBlockEntity(MACHINE);
        Map<Item, Integer> out = new HashMap<>();
        for (int i = 0; i < be.outputInv.getSlots(); i++) {
            ItemStack s = be.outputInv.getStackInSlot(i);
            if (!s.isEmpty()) out.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return out;
    }

    /**
     * Cobblestone (which Create's own crushing keeps for itself) comes apart into every element the Material Reducer
     * gives for it, all eight, and the outputs can be taken out from below. Facing north, the Reducer's glass is on the
     * north side and its funnel intakes are west and east: things go in only through those.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void reducerBreaksDownCobblestone(GameTestHelper helper) {
        place(helper, EduCreateBlocks.MECHANICAL_REDUCER.get().defaultBlockState());
        Map<Item, Integer> expected = new HashMap<>();
        for (ItemStack s : Chemistry.reduce(new ItemStack(Items.COBBLESTONE))) expected.merge(s.getItem(), s.getCount(), Integer::sum);
        helper.assertTrue(expected.size() == 8, "cobblestone should reduce to 8 elements, not " + expected.size());

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(((ChemistryMachineBlockEntity) helper.getBlockEntity(MACHINE)).getSpeed() != 0, "not turning"))
            .thenExecute(() -> {
                for (Direction side : new Direction[] {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH}) {
                    helper.assertTrue(insert(helper, side, new ItemStack(Items.COBBLESTONE)).getCount() == 1,
                        "cobblestone went in from " + side + ", which has no funnel intake");
                }
                helper.assertTrue(!insert(helper, Direction.WEST, new ItemStack(item("edu:element_8"))).isEmpty(), "an element was taken in");
                helper.assertTrue(insert(helper, Direction.EAST, new ItemStack(Items.COBBLESTONE)).isEmpty(), "cobblestone wasn't taken in from the east intake");
            })
            .thenWaitUntil(() -> helper.assertTrue(outputs(helper).equals(expected), "outputs so far: " + outputs(helper)))
            .thenExecute(() -> {
                // a funnel or chute under it can take the elements out, but not put them back in or take the input
                IItemHandler inv = items(helper, Direction.DOWN);
                int extracted = 0;
                for (int slot = 0; slot < inv.getSlots(); slot++) extracted += inv.extractItem(slot, 64, false).getCount();
                helper.assertTrue(extracted == expected.values().stream().mapToInt(Integer::intValue).sum(), "extracted " + extracted);
            })
            .thenSucceed();
    }

    /**
     * Set to Water, the Compounder takes Hydrogen and Oxygen but not Carbon. A whole stack of Hydrogen doesn't crowd the
     * Oxygen out, and 64 Hydrogen and 2 Oxygen make exactly 2 Water.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void compounderMakesWater(GameTestHelper helper) {
        place(helper, EduCreateBlocks.MECHANICAL_COMPOUNDER.get().defaultBlockState());
        Item water = item("edu:water");
        Item hydrogen = item("edu:element_1");

        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(((ChemistryMachineBlockEntity) helper.getBlockEntity(MACHINE)).getSpeed() != 0, "not turning"))
            .thenExecute(() -> {
                MechanicalCompounderBlockEntity be = (MechanicalCompounderBlockEntity) helper.getBlockEntity(MACHINE);
                helper.assertTrue(!insert(helper, new ItemStack(hydrogen)).isEmpty(), "took Hydrogen with no compound set");
                be.filtering.setFilter(new ItemStack(water));
                helper.assertTrue(insert(helper, new ItemStack(hydrogen, 64)).isEmpty(), "didn't take 64 Hydrogen");
                helper.assertTrue(insert(helper, new ItemStack(item("edu:element_8"), 2)).isEmpty(), "didn't take Oxygen");
                helper.assertTrue(insert(helper, new ItemStack(item("edu:element_6"))).getCount() == 1, "took Carbon");
            })
            .thenWaitUntil(() -> helper.assertTrue(outputs(helper).getOrDefault(water, 0) == 2, "outputs so far: " + outputs(helper)))
            .thenIdle(40)
            .thenExecute(() -> {
                MechanicalCompounderBlockEntity be = (MechanicalCompounderBlockEntity) helper.getBlockEntity(MACHINE);
                helper.assertTrue(outputs(helper).getOrDefault(water, 0) == 2, "made more than 2 Water: " + outputs(helper));
                int hydrogenLeft = 0;
                for (int i = 0; i < be.inputInv.getSlots(); i++) {
                    if (be.inputInv.getStackInSlot(i).is(hydrogen)) hydrogenLeft += be.inputInv.getStackInSlot(i).getCount();
                }
                helper.assertTrue(hydrogenLeft == 60, "Hydrogen left: " + hydrogenLeft);
            })
            .thenSucceed();
    }

    private MachineTests() {
    }
}
