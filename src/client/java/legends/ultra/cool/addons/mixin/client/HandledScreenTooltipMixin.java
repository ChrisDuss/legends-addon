package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.storage.VaultStorageManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenTooltipMixin {
    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void legends$suppressTooltipWhenVaultBrowserOverlayIsOpen(
            GuiGraphicsExtractor context,
            int mouseX,
            int mouseY,
            CallbackInfo ci
    ) {
        if (VaultStorageManager.hasBrowserOverlay((AbstractContainerScreen<?>) (Object) this)) {
            ci.cancel();
        }
    }
}
