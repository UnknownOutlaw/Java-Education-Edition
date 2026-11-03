package edu.chemistry.item;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Sparklers and glow sticks remember being lit in their NBT, which also switches their item model ("edu:lit"). */
public final class LitState {
    public static boolean isLit(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean("Lit");
    }

    public static void setLit(ItemStack stack, boolean lit) {
        if (lit) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            stack.getTagCompound().setBoolean("Lit", true);
        } else if (stack.hasTagCompound()) {
            stack.getTagCompound().removeTag("Lit");
            if (stack.getTagCompound().isEmpty()) stack.setTagCompound(null);
        }
    }

    private LitState() {
    }
}
