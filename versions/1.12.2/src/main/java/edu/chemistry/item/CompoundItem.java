package edu.chemistry.item;

import edu.chemistry.data.ChemData;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

public class CompoundItem extends Item {
    private final int index;

    public CompoundItem(int index) {
        this.index = index;
    }

    public String compoundId() {
        return ChemData.COMPOUND_IDS[this.index];
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        String formula = ChemData.COMPOUND_FORMULAS[this.index];
        if (!formula.isEmpty()) tooltip.add(TextFormatting.GRAY + formula);
    }
}
