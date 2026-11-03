package edu.chemistry.registry;

import edu.chemistry.EduMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

/**
 * The Chemist villager. Minecraft 1.12's villagers are born into their jobs (there are no job site blocks yet), so
 * Chemists turn up like any other villager, and in the village labs. Like the newer game, two trades are picked at
 * random at each level.
 */
@Mod.EventBusSubscriber(modid = EduMod.MOD_ID)
public final class EduVillagers {
    public static VillagerRegistry.VillagerProfession CHEMIST;

    private EduVillagers() {
    }

    private static final class Trade {
        final String wants;
        final int wantsCount;
        final String gives;
        final int givesCount;
        final int maxUses;

        Trade(String wants, int wantsCount, String gives, int givesCount, int maxUses) {
            this.wants = wants;
            this.wantsCount = wantsCount;
            this.gives = gives;
            this.givesCount = givesCount;
            this.maxUses = maxUses;
        }

        MerchantRecipe offer() {
            Item buy = Item.getByNameOrId(this.wants);
            Item sell = Item.getByNameOrId(this.gives);
            if (buy == null || sell == null) return null;
            return new MerchantRecipe(new ItemStack(buy, this.wantsCount), ItemStack.EMPTY, new ItemStack(sell, this.givesCount), 0, this.maxUses);
        }
    }

    private static Trade t(String wants, int wantsCount, String gives, int givesCount, int maxUses) {
        return new Trade(wants, wantsCount, gives, givesCount, maxUses);
    }

    /** the same table as the newer builds' Chemist trades, by level */
    private static final Trade[][] TRADES = {
        {t("minecraft:sand", 24, "minecraft:emerald", 1, 16), t("minecraft:coal", 15, "minecraft:emerald", 1, 16),
            t("minecraft:emerald", 1, "edu:element_1", 6, 12), t("minecraft:emerald", 1, "edu:element_8", 6, 12),
            t("minecraft:emerald", 1, "edu:element_6", 6, 12)},
        {t("minecraft:glass_bottle", 8, "minecraft:emerald", 1, 12), t("minecraft:emerald", 1, "edu:salt", 4, 12),
            t("minecraft:emerald", 2, "edu:element_2", 6, 12), t("minecraft:emerald", 2, "edu:element_11", 4, 12),
            t("minecraft:emerald", 1, "edu:colored_torch_red", 4, 12)},
        {t("minecraft:quartz", 12, "minecraft:emerald", 1, 12), t("minecraft:emerald", 3, "edu:bleach", 1, 12),
            t("minecraft:emerald", 3, "edu:glow_stick_lime", 1, 12), t("minecraft:emerald", 3, "edu:sparkler_orange", 1, 12),
            t("minecraft:emerald", 2, "edu:luminol", 2, 12)},
        {t("minecraft:blaze_powder", 3, "minecraft:emerald", 1, 12), t("minecraft:emerald", 5, "edu:balloon_red", 1, 12),
            t("minecraft:emerald", 6, "edu:antidote", 1, 12), t("minecraft:emerald", 6, "edu:tonic", 1, 12),
            t("minecraft:emerald", 8, "edu:underwater_tnt", 2, 12), t("minecraft:emerald", 5, "edu:ice_bomb", 4, 12)},
        {t("minecraft:emerald", 32, "edu:material_reducer", 1, 3), t("minecraft:emerald", 10, "edu:elixir", 1, 12),
            t("minecraft:emerald", 4, "edu:super_fertilizer", 4, 12)},
    };

    /** two of a level's trades, picked at random */
    private static EntityVillager.ITradeList pick(Trade[] level) {
        return (IMerchant merchant, MerchantRecipeList recipes, Random random) -> {
            List<Trade> left = new ArrayList<>(java.util.Arrays.asList(level));
            for (int n = 0; n < 2 && !left.isEmpty(); n++) {
                MerchantRecipe r = left.remove(random.nextInt(left.size())).offer();
                if (r != null) recipes.add(r);
            }
        };
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<VillagerRegistry.VillagerProfession> event) {
        // the plain villager underneath, with the Chemist's clothes drawn over it by the client
        CHEMIST = new VillagerRegistry.VillagerProfession(EduMod.MOD_ID + ":chemist", "minecraft:textures/entity/villager/villager.png",
            "minecraft:textures/entity/zombie_villager/zombie_villager.png");
        event.getRegistry().register(CHEMIST);
        VillagerRegistry.VillagerCareer career = new VillagerRegistry.VillagerCareer(CHEMIST, "chemist");
        for (int level = 0; level < TRADES.length; level++) career.addTrade(level + 1, pick(TRADES[level]));
    }
}
