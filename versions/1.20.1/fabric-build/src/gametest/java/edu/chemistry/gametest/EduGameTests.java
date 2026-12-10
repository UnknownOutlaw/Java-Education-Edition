package edu.chemistry.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootDataType;

/** Checks that 1.20.1 reads the mod's data: recipes, advancements, the lab's loot table and the village labs. */
public class EduGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void dataLoads(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals("edu")).count();
        long advancements = server.getAdvancements().getAllAdvancements().stream().filter(a -> a.getId().getNamespace().equals("edu")).count();
        boolean loot = server.getLootData().getElement(LootDataType.TABLE, new ResourceLocation("edu", "chests/village/chemist_lab")) != null;
        int labs = 0;
        for (String biome : new String[] {"plains", "desert", "savanna", "snowy", "taiga"}) {
            if (server.getStructureManager().get(new ResourceLocation("edu", "village/" + biome + "/houses/chemist_lab")).isPresent()) labs++;
        }
        String report = "EDU-CHECK recipes=" + recipes + " advancements=" + advancements + " loot=" + loot + " labs=" + labs;
        System.out.println(report);
        if (recipes < EXPECTED_RECIPES || advancements < EXPECTED_ADVANCEMENTS || !loot || labs != 5) throw new GameTestAssertException(report);
        helper.succeed();
    }

    static final int EXPECTED_RECIPES = Integer.getInteger("edu.recipes", 1);
    static final int EXPECTED_ADVANCEMENTS = Integer.getInteger("edu.advancements", 1);
}
