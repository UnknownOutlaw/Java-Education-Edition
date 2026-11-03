package edu.chemistry;

import edu.chemistry.entity.NpcNetwork;
import edu.chemistry.menu.EduGuiHandler;
import edu.chemistry.menu.EduMenu;
import edu.chemistry.network.ChalkboardNetwork;
import edu.chemistry.registry.EduItems;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

/** The parts of the mod both a dedicated server and a game client run. */
public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new EduEvents());
        EduMenu.registerNetwork();
        NpcNetwork.register();
        ChalkboardNetwork.register();
        edu.chemistry.agent.Agents.init();
        edu.chemistry.code.CodeConnection.registerNetwork();
        edu.chemistry.photo.PhotoNetwork.register();
    }

    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(EduMod.INSTANCE, new EduGuiHandler());
        edu.chemistry.world.EduVillages.init();
        registerMedicines();
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    public void serverStarting(FMLServerStartingEvent event) {
        EduEvents.reset();
        event.registerServerCommand(new WorldBuilderCommand("wb"));
        event.registerServerCommand(new WorldBuilderCommand("worldbuilder"));
        event.registerServerCommand(new edu.chemistry.agent.AgentCommand());
    }

    /** the client's screen for a chemistry table's menu (the server has none) */
    public GuiScreen screen(int id, EduMenu menu) {
        return null;
    }

    /**
     * Bedrock's medicines are brewed in a brewing stand: an awkward potion plus silver (antidote), cobalt (elixir),
     * calcium (eye drops) or bismuth (tonic).
     */
    private static void registerMedicines() {
        Object[][] medicines = {{47, EduItems.ANTIDOTE}, {27, EduItems.ELIXIR}, {20, EduItems.EYE_DROPS}, {83, EduItems.TONIC}};
        for (Object[] m : medicines) {
            Item element = EduItems.ELEMENTS[(Integer) m[0]];
            Item medicine = (Item) m[1];
            BrewingRecipeRegistry.addRecipe(new IBrewingRecipe() {
                @Override
                public boolean isInput(ItemStack input) {
                    return input.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem(input) == PotionTypes.AWKWARD;
                }

                @Override
                public boolean isIngredient(ItemStack ingredient) {
                    return ingredient.getItem() == element;
                }

                @Override
                public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
                    return this.isInput(input) && this.isIngredient(ingredient) ? new ItemStack(medicine) : ItemStack.EMPTY;
                }
            });
        }
    }
}
