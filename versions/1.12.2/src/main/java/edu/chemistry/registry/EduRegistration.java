package edu.chemistry.registry;

import edu.chemistry.EduMod;
import edu.chemistry.block.ChalkboardTile;
import edu.chemistry.data.ChemData;
import edu.chemistry.item.IceBombItem;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Everything the mod adds to the game's registries, each in Forge's registration event for it. */
@Mod.EventBusSubscriber(modid = EduMod.MOD_ID)
public final class EduRegistration {
    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> event) {
        EduBlocks.init();
        for (Block b : EduBlocks.ALL) event.getRegistry().register(b);
        GameRegistry.registerTileEntity(ChalkboardTile.class, EduMod.id("chalkboard"));
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        EduItems.init();
        for (Item i : EduItems.ALL) event.getRegistry().register(i);
        EduTabs.init();
        IceBombItem.registerDispenser(EduItems.ICE_BOMB);
        EduMod.LOG.info("Education Edition chemistry loaded: {} elements, {} compounds", 118, ChemData.COMPOUND_IDS.length);
    }

    @SubscribeEvent
    public static void sounds(RegistryEvent.Register<SoundEvent> event) {
        for (SoundEvent s : EduSounds.ALL) event.getRegistry().register(s);
    }

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<net.minecraft.item.crafting.IRecipe> event) {
        EduRecipes.init(event.getRegistry());
    }

    @SubscribeEvent
    public static void entities(RegistryEvent.Register<EntityEntry> event) {
        EduEntities.init(event.getRegistry());
    }

    private EduRegistration() {
    }
}
