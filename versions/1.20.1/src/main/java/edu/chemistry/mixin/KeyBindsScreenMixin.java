package edu.chemistry.mixin;

import edu.chemistry.client.ControlTips;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Control Tips on/off toggle, in the Key Binds menu (Options > Controls > Key Binds): a full-width button above
 * Reset Keys and Done, with the list of keys made shorter to fit it.
 */
@Mixin(KeyBindsScreen.class)
public abstract class KeyBindsScreenMixin extends Screen {
    /** the toggle's height plus the gap above the bottom buttons */
    private static final int EDU_EXTRA_FOOTER = 24;

    @Shadow
    private KeyBindsList keyBindsList;

    protected KeyBindsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void edu$controlTipsToggle(CallbackInfo ci) {
        ControlTips.ensureLoaded();
        // as wide as the Reset Keys and Done buttons together, just above them
        this.addRenderableWidget(ControlTips.OPTION.createButton(this.minecraft.options, this.width / 2 - 155, this.height - 29 - EDU_EXTRA_FOOTER, 310));
        this.keyBindsList.updateSize(this.width + 45, this.height, 20, this.height - 32 - EDU_EXTRA_FOOTER);
    }
}
