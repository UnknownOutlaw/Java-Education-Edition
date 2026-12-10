package edu.chemistry.mixin;

import edu.chemistry.entity.BalloonEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clicking a lead knot on a fence unties any balloons tied there (they float away); other mobs work as in vanilla. */
@Mixin(LeashFenceKnotEntity.class)
public abstract class LeashFenceKnotMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void edu$untieBalloons(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        LeashFenceKnotEntity self = (LeashFenceKnotEntity) (Object) this;
        if (self.level().isClientSide()) return;
        AABB area = new AABB(self.getPos()).inflate(7.0);
        // a player bringing their own leashed mobs to the knot ties them up, as in vanilla
        if (!self.level().getEntitiesOfClass(Mob.class, area, m -> m.getLeashHolder() == player).isEmpty()) return;
        java.util.List<BalloonEntity> balloons = self.level().getEntitiesOfClass(BalloonEntity.class, area, b -> b.getLeashHolder() == self);
        if (balloons.isEmpty()) return;
        for (BalloonEntity balloon : balloons) balloon.untie();
        // mobs still tied here keep the knot; otherwise the balloons letting go already took it away
        cir.setReturnValue(InteractionResult.SUCCESS);
    }
}
