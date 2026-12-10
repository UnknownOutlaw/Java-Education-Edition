package edu.chemistry.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Sparklers and glow sticks store "lit" as custom model data 1, which also switches their item model. */
public final class LitState {
    private static final String KEY = "CustomModelData";

    public static boolean isLit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getInt(KEY) == 1;
    }

    public static void setLit(ItemStack stack, boolean lit) {
        if (lit) {
            stack.getOrCreateTag().putInt(KEY, 1);
        } else {
            stack.removeTagKey(KEY);
        }
    }

    private LitState() {
    }
}
