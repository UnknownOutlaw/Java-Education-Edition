package edu.chemistry;

import edu.chemistry.network.EduNetwork;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Education Edition for Minecraft 1.12.2 (Forge). The same mod as on Minecraft 26.1.2, 26.3 and 1.21.1, written for the
 * older game: blocks with data values, Forge events instead of mixins, and the mod's own network channel.
 */
@Mod(modid = EduMod.MOD_ID, name = "Education Edition", version = EduMod.VERSION, acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:forge@[14.23.5.2847,);after:jei@[4.16,)", guiFactory = "edu.chemistry.client.gui.EduGuiFactory")
public final class EduMod {
    public static final String MOD_ID = "edu";
    public static final String VERSION = "2.2.2+1.12.2";
    public static final Logger LOG = LogManager.getLogger("Education Chemistry");

    @Mod.Instance(MOD_ID)
    public static EduMod INSTANCE;

    @SidedProxy(clientSide = "edu.chemistry.client.ClientProxy", serverSide = "edu.chemistry.CommonProxy")
    public static CommonProxy PROXY;

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EduNetwork.init();
        PROXY.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        PROXY.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        PROXY.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        PROXY.serverStarting(event);
    }
}
