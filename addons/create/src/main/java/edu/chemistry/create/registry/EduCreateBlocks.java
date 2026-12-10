package edu.chemistry.create.registry;

import edu.chemistry.create.EduCreate;
import edu.chemistry.create.machine.MachineBlockItem;
import edu.chemistry.create.machine.MechanicalCompounderBlock;
import edu.chemistry.create.machine.MechanicalCompounderBlockEntity;
import edu.chemistry.create.machine.MechanicalReducerBlock;
import edu.chemistry.create.machine.MechanicalReducerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EduCreateBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EduCreate.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EduCreate.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EduCreate.MOD_ID);

    public static final DeferredBlock<MechanicalReducerBlock> MECHANICAL_REDUCER =
        BLOCKS.register("mechanical_reducer", () -> new MechanicalReducerBlock(machineProperties()));
    public static final DeferredBlock<MechanicalCompounderBlock> MECHANICAL_COMPOUNDER =
        BLOCKS.register("mechanical_compounder", () -> new MechanicalCompounderBlock(machineProperties()));

    public static final DeferredItem<BlockItem> MECHANICAL_REDUCER_ITEM =
        ITEMS.register("mechanical_reducer", () -> new MachineBlockItem(MECHANICAL_REDUCER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> MECHANICAL_COMPOUNDER_ITEM =
        ITEMS.register("mechanical_compounder", () -> new MachineBlockItem(MECHANICAL_COMPOUNDER.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalReducerBlockEntity>> MECHANICAL_REDUCER_BE =
        BLOCK_ENTITIES.register("mechanical_reducer", () -> BlockEntityType.Builder.of(
            (pos, state) -> new MechanicalReducerBlockEntity(EduCreateBlocks.MECHANICAL_REDUCER_BE.get(), pos, state),
            MECHANICAL_REDUCER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalCompounderBlockEntity>> MECHANICAL_COMPOUNDER_BE =
        BLOCK_ENTITIES.register("mechanical_compounder", () -> BlockEntityType.Builder.of(
            (pos, state) -> new MechanicalCompounderBlockEntity(EduCreateBlocks.MECHANICAL_COMPOUNDER_BE.get(), pos, state),
            MECHANICAL_COMPOUNDER.get()).build(null));

    /** like Create's Millstone: stone, mined with a pickaxe */
    private static BlockBehaviour.Properties machineProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F).sound(SoundType.STONE)
            .requiresCorrectToolForDrops().noOcclusion();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }

    private EduCreateBlocks() {
    }
}
