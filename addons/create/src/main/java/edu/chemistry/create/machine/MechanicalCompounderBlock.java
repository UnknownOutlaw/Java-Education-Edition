package edu.chemistry.create.machine;

import edu.chemistry.create.registry.EduCreateBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class MechanicalCompounderBlock extends ChemistryMachineBlock<MechanicalCompounderBlockEntity> {
    public MechanicalCompounderBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<MechanicalCompounderBlockEntity> getBlockEntityClass() {
        return MechanicalCompounderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MechanicalCompounderBlockEntity> getBlockEntityType() {
        return EduCreateBlocks.MECHANICAL_COMPOUNDER_BE.get();
    }
}
