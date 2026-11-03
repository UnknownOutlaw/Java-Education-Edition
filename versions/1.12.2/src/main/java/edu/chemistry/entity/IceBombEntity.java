package edu.chemistry.entity;

import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduSounds;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Freezes the water in a 3x3x3 area where it lands. Does no damage. */
public class IceBombEntity extends EntityThrowable {
    public IceBombEntity(World world) {
        super(world);
    }

    public IceBombEntity(World world, EntityLivingBase owner) {
        super(world, owner);
    }

    public IceBombEntity(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == 3) {
            int item = Item.getIdFromItem(EduItems.ICE_BOMB);
            for (int i = 0; i < 8; i++) {
                this.world.spawnParticle(EnumParticleTypes.ITEM_CRACK, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, item);
            }
            for (int i = 0; i < 12; i++) {
                this.world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, this.posX, this.posY, this.posZ,
                    (this.rand.nextDouble() - 0.5) * 0.3, this.rand.nextDouble() * 0.2, (this.rand.nextDouble() - 0.5) * 0.3);
            }
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // landing in water counts as a hit, so it freezes the water around it (and anyone throwing it under water)
        if (!this.isDead && this.world instanceof WorldServer && this.isInWater()) {
            this.freeze(new BlockPos(this));
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (!this.world.isRemote && !this.isDead) {
            this.freeze(new BlockPos(result.hitVec));
        }
    }

    private void freeze(BlockPos center) {
        for (BlockPos p : BlockPos.getAllInBox(center.add(-1, -1, -1), center.add(1, 1, 1))) {
            IBlockState state = this.world.getBlockState(p);
            if (state.getBlock() instanceof BlockLiquid && state.getMaterial() == Material.WATER) {
                this.world.setBlockState(p, Blocks.ICE.getDefaultState());
            }
        }
        this.world.playSound(null, this.posX, this.posY, this.posZ, EduSounds.ICE_BOMB_HIT, SoundCategory.NEUTRAL, 1.0F, 1.5F);
        this.world.setEntityState(this, (byte) 3);
        this.setDead();
    }
}
