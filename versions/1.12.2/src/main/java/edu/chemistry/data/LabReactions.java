package edu.chemistry.data;

import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduSounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** Lab table reactions. Anything that isn't a known reaction turns into garbage with a random effect. */
public final class LabReactions {
    /** what a reaction needs: how to recognise it, and what it looks like (for recipe viewers) */
    private static final class Part {
        final Predicate<ItemStack> test;
        final int count;
        final Supplier<ItemStack> shown;

        Part(Predicate<ItemStack> test, int count, Supplier<ItemStack> shown) {
            this.test = test;
            this.count = count;
            this.shown = shown;
        }
    }

    private interface Effect {
        void play(WorldServer level, BlockPos pos);
    }

    private static final class Reaction {
        final String name;
        final List<Part> parts;
        final Supplier<ItemStack> result;
        final Effect effect;

        Reaction(String name, List<Part> parts, Supplier<ItemStack> result, Effect effect) {
            this.name = name;
            this.parts = parts;
            this.result = result;
            this.effect = effect;
        }
    }

    private static List<Reaction> reactions;

    private static Part item(Supplier<Item> item, int meta, int count) {
        return new Part(s -> s.getItem() == item.get() && s.getMetadata() == meta, count, () -> new ItemStack(item.get(), 1, meta));
    }

    private static Part compound(String id, int count) {
        return new Part(s -> s.getItem() == EduItems.compound(id), count, () -> new ItemStack(EduItems.compound(id)));
    }

    private static Part element(int z, int count) {
        return new Part(s -> s.getItem() == EduItems.ELEMENTS[z], count, () -> new ItemStack(EduItems.ELEMENTS[z]));
    }

    private static Part awkwardPotion() {
        return new Part(LabReactions::isAwkwardPotion, 1, () -> PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.AWKWARD));
    }

    private static boolean isAwkwardPotion(ItemStack s) {
        return s.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem(s) == PotionTypes.AWKWARD;
    }

    /** A reaction as recipe viewers (JEI) show it: the ingredients, with how many of each, and what it makes. */
    public static final class Shown {
        public final String name;
        public final List<ItemStack> inputs;
        public final ItemStack result;

        Shown(String name, List<ItemStack> inputs, ItemStack result) {
            this.name = name;
            this.inputs = inputs;
            this.result = result;
        }
    }

    public static List<Shown> shown() {
        List<Shown> out = new ArrayList<>();
        for (Reaction r : reactions()) {
            List<ItemStack> inputs = new ArrayList<>();
            for (Part part : r.parts) {
                ItemStack s = part.shown.get().copy();
                s.setCount(part.count);
                inputs.add(s);
            }
            out.add(new Shown(r.name, inputs, r.result.get()));
        }
        return out;
    }

    private static Item medicine(String id) {
        switch (id) {
            case "antidote":
                return EduItems.ANTIDOTE;
            case "elixir":
                return EduItems.ELIXIR;
            case "eye_drops":
                return EduItems.EYE_DROPS;
            default:
                return EduItems.TONIC;
        }
    }

    private static List<Reaction> reactions() {
        if (reactions != null) return reactions;
        List<Reaction> list = new ArrayList<>();
        list.add(new Reaction("bleach", Arrays.asList(compound("water", 3), compound("sodium_hypochlorite", 3)),
            () -> new ItemStack(EduItems.BLEACH), (l, p) -> {
                burst(l, p, EnumParticleTypes.FLAME, 30, 0.05);
                sound(l, p, SoundEvents.BLOCK_FIRE_AMBIENT, 2.0F, 0.8F);
            }));
        list.add(new Reaction("heat_block", Arrays.asList(element(26, 1), compound("water", 1), item(() -> Items.COAL, 1, 1),
            compound("salt", 1)),
            () -> new ItemStack(EduBlocks.HEAT_BLOCK), (l, p) -> {
                burst(l, p, EnumParticleTypes.FLAME, 20, 0.08);
                sound(l, p, SoundEvents.ENTITY_GHAST_SHOOT, 1.0F, 0.6F);
            }));
        list.add(new Reaction("ice_bomb", Arrays.asList(compound("sodium_acetate", 4)),
            () -> new ItemStack(EduItems.ICE_BOMB), (l, p) -> {
                burst(l, p, EnumParticleTypes.SNOW_SHOVEL, 30, 0.08);
                sound(l, p, SoundEvents.ENTITY_WITHER_BREAK_BLOCK, 0.5F, 1.2F);
            }));
        list.add(new Reaction("super_fertilizer", Arrays.asList(compound("ammonia", 1), element(15, 1)),
            () -> new ItemStack(EduItems.SUPER_FERTILIZER), (l, p) -> {
                burst(l, p, EnumParticleTypes.VILLAGER_HAPPY, 25, 0.05);
                sound(l, p, SoundEvents.BLOCK_GRAVEL_STEP, 1.0F, 0.3F);
            }));
        list.add(new Reaction("magnesium_salts", Arrays.asList(element(12, 1), compound("salt", 1)),
            () -> new ItemStack(EduItems.compound("magnesium_salts")), (l, p) -> {
                burst(l, p, EnumParticleTypes.SPELL, 40, 0.05);
                sound(l, p, SoundEvents.ENTITY_SKELETON_STEP, 1.0F, 0.6F);
            }));
        list.add(new Reaction("elephant_toothpaste", Arrays.asList(compound("soap", 1), compound("potassium_iodide", 1),
            compound("hydrogen_peroxide", 1)),
            () -> new ItemStack(EduItems.compound("garbage")), LabReactions::elephantToothpaste));
        // medicine: an awkward potion and one element
        Object[][] medicines = {{47, "antidote"}, {27, "elixir"}, {20, "eye_drops"}, {83, "tonic"}};
        for (Object[] m : medicines) {
            int z = (Integer) m[0];
            String id = (String) m[1];
            list.add(new Reaction(id, Arrays.asList(awkwardPotion(), element(z, 1)),
                () -> new ItemStack(medicine(id)), (l, p) -> {
                    burst(l, p, EnumParticleTypes.SPELL_WITCH, 20, 0.05);
                    sound(l, p, SoundEvents.BLOCK_BREWING_STAND_BREW, 1.0F, 1.0F);
                }));
        }
        reactions = list;
        return list;
    }

    /** Runs the reaction for the items on the table, using them up. */
    public static void react(WorldServer level, BlockPos pos, EntityPlayer player, List<ItemStack> items) {
        for (Reaction r : reactions()) {
            if (matches(r, items)) {
                for (Part part : r.parts) {
                    int left = part.count;
                    for (ItemStack s : items) {
                        if (left <= 0) break;
                        if (!s.isEmpty() && part.test.test(s)) {
                            int n = Math.min(left, s.getCount());
                            s.shrink(n);
                            left -= n;
                        }
                    }
                }
                r.effect.play(level, pos);
                popOut(level, pos, r.result.get());
                sound(level, pos, EduSounds.LAB_PRODUCT, 1.0F, 0.6F);
                return;
            }
        }
        // not a known reaction: everything is used up and turns into garbage
        for (ItemStack s : items) s.setCount(0);
        switch (level.rand.nextInt(5)) {
            case 0: // miscellaneous mystical
                burst(level, pos, EnumParticleTypes.ENCHANTMENT_TABLE, 60, 0.5);
                burst(level, pos, EnumParticleTypes.SPELL_WITCH, 20, 0.1);
                sound(level, pos, EduSounds.LAB_FIZZ, 1.0F, 0.8F);
                sound(level, pos, SoundEvents.ENTITY_TNT_PRIMED, 1.0F, 0.5F);
                break;
            case 1: // huge explosion (harmless)
                level.spawnParticle(EnumParticleTypes.EXPLOSION_HUGE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
                sound(level, pos, SoundEvents.ENTITY_LIGHTNING_IMPACT, 1.0F, 0.7F);
                sound(level, pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F, 0.9F);
                break;
            case 2: // fire and lava
                burst(level, pos, EnumParticleTypes.LAVA, 15, 0.1);
                burst(level, pos, EnumParticleTypes.FLAME, 30, 0.08);
                sound(level, pos, SoundEvents.BLOCK_FIRE_AMBIENT, 2.0F, 0.5F);
                break;
            case 3: // smoke
                burst(level, pos, EnumParticleTypes.SMOKE_LARGE, 40, 0.05);
                sound(level, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, 1.0F, 0.6F);
                break;
            default: // ignition
                burst(level, pos, EnumParticleTypes.FLAME, 50, 0.2);
                sound(level, pos, SoundEvents.ITEM_FIRECHARGE_USE, 1.0F, 0.6F);
        }
        popOut(level, pos, new ItemStack(EduItems.compound("garbage")));
    }

    private static boolean matches(Reaction r, List<ItemStack> items) {
        boolean any = false;
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            any = true;
            boolean known = false;
            for (Part part : r.parts) {
                if (part.test.test(s)) known = true;
            }
            if (!known) return false;
        }
        if (!any) return false;
        for (Part part : r.parts) {
            int have = 0;
            for (ItemStack s : items) {
                if (!s.isEmpty() && part.test.test(s)) have += s.getCount();
            }
            if (have < part.count) return false;
        }
        return true;
    }

    private static void elephantToothpaste(WorldServer level, BlockPos pos) {
        int[] colors = {0xFF4F4F, 0x4FA8FF, 0x6FFF6F, 0xFFE04F, 0xFF7FD4};
        int color = colors[level.rand.nextInt(colors.length)];
        float r = Math.max(0.001F, ((color >> 16) & 255) / 255.0F);
        float g = ((color >> 8) & 255) / 255.0F;
        float b = (color & 255) / 255.0F;
        for (int i = 0; i < 6; i++) {
            double spread = 0.25 + i * 0.05;
            for (int n = 0; n < 25; n++) {
                // coloured dust has to be sent one at a time: its speed is its colour
                double x = pos.getX() + 0.5 + level.rand.nextGaussian() * spread;
                double y = pos.getY() + 1.1 + i * 0.35 + level.rand.nextGaussian() * 0.15;
                double z = pos.getZ() + 0.5 + level.rand.nextGaussian() * spread;
                level.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, 0, r, g, b, 1.0);
            }
        }
        level.spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 40, 0.4, 0.6, 0.4, 0.05);
        sound(level, pos, EduSounds.LAB_FIZZ, 1.0F, 0.6F);
        sound(level, pos, SoundEvents.ENTITY_BLAZE_SHOOT, 1.0F, 0.9F);
    }

    private static void burst(WorldServer level, BlockPos pos, EnumParticleTypes particle, int count, double speed) {
        level.spawnParticle(particle, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, count, 0.3, 0.3, 0.3, speed);
    }

    private static void sound(WorldServer level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundCategory.BLOCKS, volume, pitch);
    }

    private static void popOut(WorldServer level, BlockPos pos, ItemStack stack) {
        EntityItem entity = new EntityItem(level, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, stack);
        entity.motionX = level.rand.nextGaussian() * 0.02;
        entity.motionY = 0.25;
        entity.motionZ = level.rand.nextGaussian() * 0.02;
        entity.setDefaultPickupDelay();
        level.spawnEntity(entity);
    }

    private LabReactions() {
    }
}
