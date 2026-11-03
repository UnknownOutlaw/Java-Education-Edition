package edu.chemistry.client;

import edu.chemistry.CommonProxy;
import edu.chemistry.EduEvents;
import edu.chemistry.EduMod;
import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.agent.AgentEntity;
import edu.chemistry.block.ChalkboardTile;
import edu.chemistry.client.code.CodeBuilderClient;
import edu.chemistry.client.gui.ChalkboardScreen;
import edu.chemistry.client.gui.CompoundCreatorScreen;
import edu.chemistry.client.gui.ElementConstructorScreen;
import edu.chemistry.client.gui.GuideBookScreen;
import edu.chemistry.client.gui.LabTableScreen;
import edu.chemistry.client.gui.MaterialReducerScreen;
import edu.chemistry.client.gui.NpcDialogScreen;
import edu.chemistry.client.photo.PhotoToast;
import edu.chemistry.client.photo.PhotoViewScreen;
import edu.chemistry.client.photo.PictureTaker;
import edu.chemistry.client.photo.PortfolioScreen;
import edu.chemistry.client.render.AgentRenderer;
import edu.chemistry.client.render.BalloonRenderer;
import edu.chemistry.client.render.ChalkboardRenderer;
import edu.chemistry.client.render.NpcRenderer;
import edu.chemistry.client.render.TripodCameraRenderer;
import edu.chemistry.client.render.UnderwaterTntRenderer;
import edu.chemistry.code.CodeConnection;
import edu.chemistry.entity.BalloonEntity;
import edu.chemistry.entity.IceBombEntity;
import edu.chemistry.entity.NpcEntity;
import edu.chemistry.entity.TripodCameraEntity;
import edu.chemistry.entity.UnderwaterPrimedTnt;
import edu.chemistry.item.BalloonItem;
import edu.chemistry.item.EduHooks;
import edu.chemistry.item.LitState;
import edu.chemistry.menu.EduGuiHandler;
import edu.chemistry.menu.EduMenu;
import edu.chemistry.menu.ElementConstructorMenu;
import edu.chemistry.menu.CompoundCreatorMenu;
import edu.chemistry.menu.LabTableMenu;
import edu.chemistry.menu.MaterialReducerMenu;
import edu.chemistry.network.EduNetwork;
import edu.chemistry.registry.EduItems;
import edu.chemistry.registry.EduTabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/** The game client's side of the mod: screens, renderers, the HUD, keys, and what the server tells the client. */
public class ClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new PictureTaker());
        MinecraftForge.EVENT_BUS.register(new PhotoToast());
        MinecraftForge.EVENT_BUS.register(new CreativeSideTabs());
        MinecraftForge.EVENT_BUS.register(new WorldOptions());

        RenderingRegistry.registerEntityRenderingHandler(BalloonEntity.class, BalloonRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(IceBombEntity.class,
            m -> new RenderSnowball<>(m, EduItems.ICE_BOMB, Minecraft.getMinecraft().getRenderItem()));
        RenderingRegistry.registerEntityRenderingHandler(UnderwaterPrimedTnt.class, UnderwaterTntRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(NpcEntity.class, NpcRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(TripodCameraEntity.class, TripodCameraRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(AgentEntity.class, AgentRenderer::new);

        Minecraft mc = Minecraft.getMinecraft();
        EduNetwork.clientThread = mc::addScheduledTask;
        EduNetwork.onClient(EduEvents.SYNC, tag -> {
            boolean was = EduRules.clientEnabled;
            EduRules.clientEnabled = tag.getBoolean("enabled");
            EduRules.clientImmutable = tag.getBoolean("immutable");
            EduPermissions.clientWorldBuilder = tag.getBoolean("wb");
            if (was != EduRules.clientEnabled) enabledChanged();
        });
        EduNetwork.onClient(CodeConnection.CODE, tag -> CodeBuilderClient.fromServer(tag.getString("json")));

        EduHooks.openGuide = () -> mc.displayGuiScreen(new GuideBookScreen());
        EduHooks.openPortfolio = () -> mc.displayGuiScreen(new PortfolioScreen());
        EduHooks.viewPhoto = stack -> mc.displayGuiScreen(new PhotoViewScreen(stack));
        EduHooks.takePicture = PictureTaker::request;
        EduHooks.openChalkboard = pos -> mc.displayGuiScreen(new ChalkboardScreen(pos));
        EduHooks.isLocalPlayer = e -> e == mc.player;
        NpcEntity.openScreen = npc -> mc.displayGuiScreen(new NpcDialogScreen(npc));
    }

    /** the Education Edition switch changed in the world you're in: the creative tab and recipe viewers follow it */
    static void enabledChanged() {
        EduTabs.showItems(EduRules.clientEnabled);
        CreativeSideTabs.rebuildSearch();
        EduRules.onClientEnabledChanged.run();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        ClientRegistry.bindTileEntitySpecialRenderer(ChalkboardTile.class, new ChalkboardRenderer());
        ClientRegistry.registerKeyBinding(CodeBuilderClient.KEY);
        ClientRegistry.registerKeyBinding(ControlTips.TOGGLE_KEY);
        chemistClothes();
        // balloons in the inventory take their dye colour (layer 0 is the balloon, layer 1 its shine and string)
        for (Item item : EduItems.BALLOONS.values()) {
            int color = ((BalloonItem) item).color().getColorValue();
            Minecraft.getMinecraft().getItemColors().registerItemColorHandler((stack, layer) -> layer == 0 ? color : -1, item);
        }
    }

    /** draws the Chemist's clothes over villagers and zombie villagers that are Chemists */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void chemistClothes() {
        net.minecraft.client.renderer.entity.RenderManager map = Minecraft.getMinecraft().getRenderManager();
        net.minecraft.client.renderer.entity.Render villager = map.getEntityClassRenderObject(net.minecraft.entity.passive.EntityVillager.class);
        if (villager instanceof net.minecraft.client.renderer.entity.RenderLivingBase) {
            ((net.minecraft.client.renderer.entity.RenderLivingBase) villager).addLayer(
                new edu.chemistry.client.render.ChemistLayer((net.minecraft.client.renderer.entity.RenderLivingBase) villager, false));
        }
        net.minecraft.client.renderer.entity.Render zombie = map.getEntityClassRenderObject(net.minecraft.entity.monster.EntityZombieVillager.class);
        if (zombie instanceof net.minecraft.client.renderer.entity.RenderLivingBase) {
            ((net.minecraft.client.renderer.entity.RenderLivingBase) zombie).addLayer(
                new edu.chemistry.client.render.ChemistLayer((net.minecraft.client.renderer.entity.RenderLivingBase) zombie, true));
        }
    }

    /** lit glow sticks and sparklers have their own look */
    public static void litModels() {
        ResourceLocation lit = EduMod.id("lit");
        for (Item item : EduItems.GLOW_STICKS.values()) item.addPropertyOverride(lit, (stack, world, entity) -> LitState.isLit(stack) ? 1.0F : 0.0F);
        for (Item item : EduItems.SPARKLERS.values()) item.addPropertyOverride(lit, (stack, world, entity) -> LitState.isLit(stack) ? 1.0F : 0.0F);
    }

    @Override
    public GuiScreen screen(int id, EduMenu menu) {
        switch (id) {
            case EduGuiHandler.ELEMENT_CONSTRUCTOR:
                return new ElementConstructorScreen((ElementConstructorMenu) menu);
            case EduGuiHandler.COMPOUND_CREATOR:
                return new CompoundCreatorScreen((CompoundCreatorMenu) menu);
            case EduGuiHandler.LAB_TABLE:
                return new LabTableScreen((LabTableMenu) menu);
            case EduGuiHandler.MATERIAL_REDUCER:
                return new MaterialReducerScreen((MaterialReducerMenu) menu);
            default:
                return null;
        }
    }
}
