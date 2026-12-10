package edu.chemistry.gametest;

import edu.chemistry.tour.ScreenTour;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Fabric's hook for the screen tour (only with -Dedu.screentour). Never part of the released jar. */
public class EduScreenTour implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!ScreenTour.enabled()) return;
        ScreenTour tour = new ScreenTour();
        ClientTickEvents.END_CLIENT_TICK.register(tour::tick);
    }
}
