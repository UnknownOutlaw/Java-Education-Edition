package edu.chemistry.client;

import edu.chemistry.EduRules;
import java.lang.reflect.Field;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** An "Education Edition: ON/OFF" button on the Create New World screen, like Bedrock's. */
public final class WorldOptions {
    private static final int BUTTON = 0xED0;
    private static Field moreOptions;
    private GuiScreen screen;

    private static String label() {
        return I18n.format("selectWorld.edu.education") + ": " + I18n.format(EduRules.newWorldValue ? "options.on" : "options.off");
    }

    @SubscribeEvent
    public void init(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof GuiCreateWorld)) return;
        // a new Create New World screen starts with it off, like Bedrock
        if (event.getGui() != this.screen) {
            this.screen = event.getGui();
            EduRules.newWorldValue = false;
        }
        GuiScreen gui = event.getGui();
        event.getButtonList().add(new GuiButton(BUTTON, gui.width / 2 - 75, 148, 150, 20, label()));
    }

    @SubscribeEvent
    public void draw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (!(event.getGui() instanceof GuiCreateWorld)) return;
        boolean more = false;
        try {
            if (moreOptions == null) moreOptions = ControlTips.field(GuiCreateWorld.class, "field_146344_y", "inMoreWorldOptionsDisplay");
            more = moreOptions.getBoolean(event.getGui());
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // show it anyway
        }
        for (GuiButton b : ((GuiScreenAccess) () -> event.getGui()).buttons()) if (b.id == BUTTON) b.visible = !more;
    }

    @SubscribeEvent
    public void click(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.getGui() instanceof GuiCreateWorld) || event.getButton().id != BUTTON) return;
        EduRules.newWorldValue = !EduRules.newWorldValue;
        event.getButton().displayString = label();
        event.setCanceled(true);
    }

    /** a screen's buttons (they're protected) */
    private interface GuiScreenAccess {
        GuiScreen screen();

        default java.util.List<GuiButton> buttons() {
            try {
                Field f = ControlTips.field(GuiScreen.class, "field_146292_n", "buttonList");
                @SuppressWarnings("unchecked")
                java.util.List<GuiButton> list = (java.util.List<GuiButton>) f.get(this.screen());
                return list;
            } catch (ReflectiveOperationException e) {
                return java.util.Collections.emptyList();
            }
        }
    }
}
