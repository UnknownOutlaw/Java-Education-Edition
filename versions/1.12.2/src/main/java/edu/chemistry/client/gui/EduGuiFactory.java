package edu.chemistry.client.gui;

import edu.chemistry.client.ControlTips;
import java.util.Collections;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.IModGuiFactory;

/** The mod's settings (Mods, Education Edition, Config): the control tips on or off. */
public class EduGuiFactory implements IModGuiFactory {
    @Override
    public void initialize(Minecraft mc) {
    }

    @Override
    public boolean hasConfigGui() {
        return true;
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parent) {
        return new Settings(parent);
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return Collections.emptySet();
    }

    static final class Settings extends GuiScreen {
        private final GuiScreen parent;

        Settings(GuiScreen parent) {
            this.parent = parent;
        }

        private static String label() {
            return I18n.format("options.edu.control_tips") + ": " + I18n.format(ControlTips.enabled() ? "options.on" : "options.off");
        }

        @Override
        public void initGui() {
            this.buttonList.clear();
            this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 6 + 24, 200, 20, label()));
            this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 6 + 168, 200, 20, I18n.format("gui.done")));
        }

        @Override
        protected void actionPerformed(GuiButton button) {
            if (button.id == 0) {
                ControlTips.setEnabled(!ControlTips.enabled());
                button.displayString = label();
            } else {
                this.mc.displayGuiScreen(this.parent);
            }
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            this.drawDefaultBackground();
            this.drawCenteredString(this.fontRenderer, "Education Edition", this.width / 2, 15, 0xFFFFFF);
            super.drawScreen(mouseX, mouseY, partial);
            if (this.buttonList.get(0).isMouseOver()) {
                GuiUtil.tooltip(this, this.fontRenderer.listFormattedStringToWidth(I18n.format("options.edu.control_tips.tooltip"), 200), mouseX, mouseY);
            }
        }
    }
}
