package edu.chemistry.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Item stack helpers that newer Minecraft versions have built in. */
public final class Stacks {
    /** uses up items from the stack, unless the player is in creative mode */
    public static void consume(ItemStack stack, int count, @Nullable Player player) {
        if (player == null || !player.getAbilities().instabuild) stack.shrink(count);
    }

    private Stacks() {
    }
}
