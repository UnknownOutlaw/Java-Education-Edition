package edu.chemistry.item;

import edu.chemistry.data.ChemData;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

@SuppressWarnings("deprecation")
public class ElementBlockItem extends ItemBlock {
    private final int atomicNumber;

    public ElementBlockItem(Block block, int atomicNumber) {
        super(block);
        this.atomicNumber = atomicNumber;
    }

    public int atomicNumber() {
        return this.atomicNumber;
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        if (this.atomicNumber == 0) {
            tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("tooltip.edu.element.unknown"));
            return;
        }
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocalFormatted("tooltip.edu.element.symbol", ChemData.SYMBOLS[this.atomicNumber]));
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocalFormatted("tooltip.edu.element.number", this.atomicNumber));
        tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocalFormatted("tooltip.edu.element.mass", ChemData.MASS[this.atomicNumber]));
    }
}
