package edu.chemistry.item;

import edu.chemistry.EduRules;
import edu.chemistry.entity.BalloonEntity;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockWall;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Use on a fence or wall to tie it there, on a mob to tie it to the mob, or on any other block to let it float away. */
public class BalloonItem extends Item {
    /** mobs a balloon can't be tied to (same exceptions as Bedrock) */
    private static final Set<String> CANNOT_ATTACH = new HashSet<>(Arrays.asList("ender_dragon", "wither", "ghast"));

    /** mobs that take a balloon even though Java won't tie a lead to them (Bedrock's balloon mass list) */
    private static final Set<String> ALWAYS = new HashSet<>(Arrays.asList("ocelot", "parrot", "squid", "polar_bear", "villager_golem",
        "snowman", "rabbit", "chicken", "wolf"));

    private final EnumDyeColor color;

    public BalloonItem(EnumDyeColor color) {
        this.color = color;
    }

    public EnumDyeColor color() {
        return this.color;
    }

    public static boolean isFenceOrWall(Block block) {
        return block instanceof BlockFence || block instanceof BlockWall;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        if (!world.isRemote) {
            BalloonEntity balloon;
            if (isFenceOrWall(world.getBlockState(pos).getBlock())) {
                // one balloon per fence post
                if (BalloonEntity.hasBalloonOn(world, pos)) return EnumActionResult.FAIL;
                balloon = BalloonEntity.create(world, this.color, new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
                balloon.attachTo(pos);
                world.playSound(null, pos, SoundEvents.ENTITY_LEASHKNOT_PLACE, SoundCategory.BLOCKS, 1.0F, 1.0F);
            } else {
                BlockPos at = pos.offset(face);
                balloon = BalloonEntity.create(world, this.color, new Vec3d(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
            }
            world.spawnEntity(balloon);
            if (!player.capabilities.isCreativeMode) player.getHeldItem(hand).shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        return tryAttach(stack, player, target) == EnumActionResult.SUCCESS;
    }

    /** Ties a balloon from {@code stack} to {@code target} (a mob or a boat) if Bedrock would allow it. */
    public EnumActionResult tryAttach(ItemStack stack, EntityPlayer player, Entity target) {
        if (!EduRules.enabled(player.world)) {
            if (player instanceof EntityPlayerMP) EduRules.tellDisabled((EntityPlayerMP) player);
            return EnumActionResult.FAIL;
        }
        if (!canAttach(target)) return EnumActionResult.PASS;
        if (!player.world.isRemote) {
            BalloonEntity balloon = BalloonEntity.create(player.world, this.color, target.getPositionVector());
            balloon.attachTo(target);
            player.world.spawnEntity(balloon);
            player.world.playSound(null, target.posX, target.posY, target.posZ, SoundEvents.ENTITY_LEASHKNOT_PLACE, SoundCategory.NEUTRAL, 1.0F, 1.0F);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    /**
     * Bedrock: almost anything a lead can be tied to can take a balloon, except a few. Players can't, and a mob only
     * carries one balloon.
     */
    public static boolean canAttach(Entity target) {
        if (target instanceof EntityPlayer || target.isDead || target instanceof BalloonEntity) return false;
        ResourceLocation key = EntityList.getKey(target);
        String id = key == null ? "" : key.getPath();
        if (CANNOT_ATTACH.contains(id)) return false;
        boolean allowed = target instanceof EntityBoat
            || target instanceof EntityLiving && (ALWAYS.contains(id) || ((EntityLiving) target).canBeLeashedTo(null) && !(target instanceof IMob));
        return allowed && !BalloonEntity.hasBalloon(target);
    }
}
