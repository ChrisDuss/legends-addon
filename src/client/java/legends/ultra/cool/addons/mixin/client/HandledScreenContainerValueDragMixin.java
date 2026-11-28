package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.util.ContainerValueScanner;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenContainerValueDragMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void legends$startContainerValueDrag(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (ContainerValueScanner.mouseClicked((AbstractContainerScreen<?>) (Object) this, click.x(), click.y(), click.button())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void legends$dragContainerValueLabel(
            MouseButtonEvent click,
            double offsetX,
            double offsetY,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (ContainerValueScanner.mouseDragged((AbstractContainerScreen<?>) (Object) this, click.x(), click.y(), click.button())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void legends$releaseContainerValueDrag(MouseButtonEvent click, CallbackInfoReturnable<Boolean> cir) {
        if (ContainerValueScanner.mouseReleased()) {
            cir.setReturnValue(true);
        }
    }
}
