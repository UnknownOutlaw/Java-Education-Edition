package edu.chemistry.item;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

/** Things only the client can do (open a screen, take a picture), filled in by the client proxy. */
public final class EduHooks {
    public static Runnable openGuide = () -> {
    };
    public static Runnable openPortfolio = () -> {
    };
    public static Consumer<ItemStack> viewPhoto = s -> {
    };
    /** take a picture: (close-up, the entity to take it from: the player, or a tripod camera) */
    public static BiConsumer<Boolean, Entity> takePicture = (c, e) -> {
    };
    public static Consumer<BlockPos> openChalkboard = p -> {
    };
    /** whether this is the player playing on this computer */
    public static java.util.function.Predicate<Entity> isLocalPlayer = e -> false;

    private EduHooks() {
    }
}
