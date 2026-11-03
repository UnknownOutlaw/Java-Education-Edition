package edu.chemistry.entity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

/** Primed underwater TNT: water does not shield blocks from its explosion. */
public class UnderwaterPrimedTnt extends EntityTNTPrimed {
    public UnderwaterPrimedTnt(World world) {
        super(world);
    }

    public UnderwaterPrimedTnt(World world, double x, double y, double z, EntityLivingBase igniter) {
        super(world, x, y, z, igniter);
    }

    /** the blast goes straight through water and lava */
    @Override
    public float getExplosionResistance(Explosion explosion, World world, BlockPos pos, IBlockState state) {
        if (state.getMaterial().isLiquid()) return 0.0F;
        return super.getExplosionResistance(explosion, world, pos, state);
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (!this.hasNoGravity()) this.motionY -= 0.04;
        this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98;
        this.motionY *= 0.98;
        this.motionZ *= 0.98;
        if (this.onGround) {
            this.motionX *= 0.7;
            this.motionZ *= 0.7;
            this.motionY *= -0.5;
        }
        int fuse = this.getFuse() - 1;
        this.setFuse(fuse);
        if (fuse <= 0) {
            this.setDead();
            if (!this.world.isRemote) {
                this.world.createExplosion(this, this.posX, this.posY + this.height / 16.0F, this.posZ, 4.0F, true);
            }
        } else {
            this.handleWaterMovement();
            this.world.spawnParticle(this.isInWater() ? EnumParticleTypes.WATER_BUBBLE : EnumParticleTypes.SMOKE_NORMAL,
                this.posX, this.posY + 0.5, this.posZ, 0.0, 0.0, 0.0);
        }
    }
}
