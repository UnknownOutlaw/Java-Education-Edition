package edu.chemistry.client;

import edu.chemistry.EduMod;
import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.block.ChalkboardBlock;
import edu.chemistry.client.code.CodeBuilderClient;
import edu.chemistry.client.photo.PhotoRender;
import edu.chemistry.item.GlowStickItem;
import edu.chemistry.item.SparklerItem;
import edu.chemistry.registry.EduBlocks;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTNT;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;

/** The client's game events: item models, the HUD, keys, Border column particles, and photos shown like maps. */
public class ClientEvents {
    /** item models are registered on the mod's event bus subscriber (it runs before the models are baked) */
    @Mod.EventBusSubscriber(modid = EduMod.MOD_ID, value = Side.CLIENT)
    public static final class Models {
        @SubscribeEvent
        public static void models(ModelRegistryEvent event) {
            ClientProxy.litModels();
            for (Item item : Item.REGISTRY) {
                if (item.getRegistryName() == null || !EduMod.MOD_ID.equals(item.getRegistryName().getNamespace())) continue;
                ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
            }
            // drawn by their renderers: their block states only need a particle texture
            for (Block b : new Block[] {EduBlocks.SLATE, EduBlocks.POSTER, EduBlocks.BOARD}) {
                ModelLoader.setCustomStateMapper(b, new StateMap.Builder().ignore(ChalkboardBlock.FACING, ChalkboardBlock.WALL).build());
            }
            ModelLoader.setCustomStateMapper(EduBlocks.UNDERWATER_TNT, new StateMap.Builder().ignore(BlockTNT.EXPLODE).build());
        }

        private Models() {
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        CodeBuilderClient.tick();
        ControlTips.tick();
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != null && mc.player != null && !mc.isGamePaused()) this.borderParticles(mc.world, mc.player.posX, mc.player.posY, mc.player.posZ);
    }

    /** Border columns near the player give off red particles drifting up and down, like Bedrock's border effect */
    private void borderParticles(World world, double px, double py, double pz) {
        if (!EduRules.clientEnabled) return;
        Random random = world.rand;
        int bx = (int) Math.floor(px);
        int bz = (int) Math.floor(pz);
        for (int i = 0; i < 40; i++) {
            int x = bx + random.nextInt(25) - 12;
            int z = bz + random.nextInt(25) - 12;
            if (!EduPermissions.isBorderColumn(world, x, z)) continue;
            for (int k = 0; k < 3; k++) {
                double y = py + random.nextDouble() * 16.0 - 8.0;
                // the redstone particle takes its colour from its speed, and drifts on its own
                world.spawnParticle(EnumParticleTypes.REDSTONE, x + random.nextDouble(), y, z + random.nextDouble(), 1.0, 0.0001, 0.0001);
            }
        }
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        ControlTips.render(event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight());
    }

    /** leaving a world: Education Edition is off until the next world says otherwise */
    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            EduPermissions.clientWorldBuilder = false;
            EduRules.clientImmutable = false;
            if (EduRules.clientEnabled) {
                EduRules.clientEnabled = false;
                ClientProxy.enabledChanged();
            }
        });
    }

    /** a photo in an item frame is shown like a map: the picture covers the frame's face */
    @SubscribeEvent
    public void itemFrame(RenderItemInFrameEvent event) {
        PhotoRender.Picture picture = PhotoRender.of(event.getItem());
        if (picture == null) return;
        PhotoRender.inFrame(picture, event.getEntityItemFrame().getRotation());
        event.setCanceled(true);
    }

    /** a photo is held like a map; a glow stick or sparkler being shaken is held up and shaken */
    @SubscribeEvent
    public void hand(RenderSpecificHandEvent event) {
        if (shakeInHand(event)) {
            event.setCanceled(true);
            return;
        }
        PhotoRender.Picture picture = PhotoRender.of(event.getItemStack());
        if (picture == null) return;
        PhotoRender.inHand(event.getHand(), event.getSwingProgress(), event.getEquipProgress(), picture);
        event.setCanceled(true);
    }

    /**
     * A glow stick or sparkler being shaken or lit: held up in front of you and shaken from side to side, the way the other
     * versions show it (the game's eating pose, shaken sideways), without the eating sound or crumbs that 1.12 ties to it.
     */
    private static boolean shakeInHand(RenderSpecificHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof GlowStickItem) && !(stack.getItem() instanceof SparklerItem)) return false;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || !player.isHandActive() || player.getActiveHand() != event.getHand() || player.getItemInUseCount() <= 0) return false;
        EnumHandSide side = event.getHand() == EnumHand.MAIN_HAND ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
        boolean right = side == EnumHandSide.RIGHT;
        int invert = right ? 1 : -1;
        float time = player.getItemInUseCount() - event.getPartialTicks() + 1.0F;
        float progress = time / stack.getMaxItemUseDuration();
        GlStateManager.pushMatrix();
        // the same size of shake as eating, but left and right
        float shake = MathHelper.cos(time / 4.0F * (float) Math.PI) * 0.1F;
        GlStateManager.translate(shake, 0.0F, 0.0F);
        // and raised in front of you the way food is
        float lift = 1.0F - (float) Math.pow(progress, 27.0);
        GlStateManager.translate(lift * 0.6F * invert, lift * -0.5F, 0.0F);
        GlStateManager.rotate(invert * lift * 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(lift * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(invert * lift * 30.0F, 0.0F, 0.0F, 1.0F);
        // where a hand holds its item (the game's own first-person placement)
        GlStateManager.translate(invert * 0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
        mc.getItemRenderer().renderItemSide(player, stack,
            right ? ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND : ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND, !right);
        GlStateManager.popMatrix();
        return true;
    }
}
