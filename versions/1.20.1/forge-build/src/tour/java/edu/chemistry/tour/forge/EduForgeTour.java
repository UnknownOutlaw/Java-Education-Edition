package edu.chemistry.tour.forge;

import edu.chemistry.tour.ScreenTour;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge's hook for the screen tour (only with -Dedu.screentour). Never part of the released jar. */
@Mod("edu_tour")
public final class EduForgeTour {
    public EduForgeTour() {
        if (FMLEnvironment.dist != Dist.CLIENT || !ScreenTour.enabled()) return;
        ScreenTour tour = new ScreenTour();
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) tour.tick(Minecraft.getInstance());
        });
    }
}
