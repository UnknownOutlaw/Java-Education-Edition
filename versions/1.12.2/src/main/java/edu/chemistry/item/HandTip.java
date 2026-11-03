package edu.chemistry.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

/** Where the end of a held sparkler or glow stick is, for its sparks and glow. */
final class HandTip {
    static Vec3d of(Entity entity, EnumHand hand) {
        float yaw = entity.rotationYaw * ((float) Math.PI / 180F);
        boolean rightHanded = !(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).getPrimaryHand() == EnumHandSide.RIGHT;
        boolean right = (hand == EnumHand.MAIN_HAND) == rightHanded;
        double side = right ? -0.38 : 0.38;
        double fx = -Math.sin(yaw) * 0.55;
        double fz = Math.cos(yaw) * 0.55;
        double sx = Math.cos(yaw) * side;
        double sz = Math.sin(yaw) * side;
        return new Vec3d(entity.posX + fx + sx, entity.posY + entity.height * 0.72, entity.posZ + fz + sz);
    }

    /** which hand holds this stack, or null */
    static EnumHand holding(Entity entity, net.minecraft.item.ItemStack stack) {
        if (!(entity instanceof EntityLivingBase)) return null;
        EntityLivingBase living = (EntityLivingBase) entity;
        if (living.getHeldItemMainhand() == stack) return EnumHand.MAIN_HAND;
        if (living.getHeldItemOffhand() == stack) return EnumHand.OFF_HAND;
        return null;
    }

    /** coloured dust (the redstone particle takes its colour from its speed when it's sent on its own) */
    static void dust(WorldServer world, Vec3d at, int rgb, int count, double spread) {
        float r = Math.max(0.001F, ((rgb >> 16) & 255) / 255.0F);
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        for (int i = 0; i < count; i++) {
            double x = at.x + (world.rand.nextGaussian() * spread);
            double y = at.y + (world.rand.nextGaussian() * spread);
            double z = at.z + (world.rand.nextGaussian() * spread);
            world.spawnParticle(net.minecraft.util.EnumParticleTypes.REDSTONE, x, y, z, 0, r, g, b, 1.0);
        }
    }

    private HandTip() {
    }
}
