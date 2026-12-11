package edu.chemistry.mixin;

import edu.chemistry.item.GlowStickItem;
import edu.chemistry.item.SparklerItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Glow sticks and sparklers are held up and shaken with the eating pose, but they aren't food: no eating sound and no
 * crumbs, so only their own sounds play, as on 26.1.2 (where eating sounds belong to food, not to the pose).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityUseEffectsMixin {
    @Inject(method = "triggerItemUseEffects", at = @At("HEAD"), cancellable = true)
    private void edu$notFood(ItemStack stack, int particles, CallbackInfo ci) {
        if (stack.getItem() instanceof GlowStickItem || stack.getItem() instanceof SparklerItem) ci.cancel();
    }
}
