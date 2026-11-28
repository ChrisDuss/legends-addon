package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.hud.widget.Defense;
import legends.ultra.cool.addons.hud.widget.Health;
import legends.ultra.cool.addons.hud.widget.Mana;
import legends.ultra.cool.addons.hud.widget.otherTypes.UIToggle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudManip {
    private Component legends$overlayBackup;

    @Inject(method = "extractHearts", at = @At("HEAD"), cancellable = true)
    private void legends$hideHealthBar(GuiGraphicsExtractor context, Player player, int x, int y, int lines, int regeneratingHeartIndex, float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
        if (UIToggle.shouldHideHealthBar()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
    private void legends$hideFoodBar(GuiGraphicsExtractor context, Player player, int top, int right, CallbackInfo ci) {
        if (UIToggle.shouldHideFoodBar()) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "extractHotbarAndDecorations",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"
            )
    )
    private void legends$hideExperienceLevel(GuiGraphicsExtractor context, Font textRenderer, int experienceLevel) {
        if (!UIToggle.shouldHideXpBar()) {
            ContextualBar.extractExperienceLevel(context, textRenderer, experienceLevel);
        }
    }

    @Inject(method = "extractOverlayMessage", at = @At("HEAD"))
    private void legends$stripHealthOverlay(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        InGameHudAccessor accessor = (InGameHudAccessor) this;
        Component overlay = accessor.legends$getOverlayMessage();
        legends$overlayBackup = overlay;
        Component stripped = Health.stripHealthOverlay(overlay);
        stripped = Mana.stripManaOverlay(stripped);
        stripped = Defense.stripDefenseOverlay(stripped);
        accessor.legends$setOverlayMessage(stripped);
    }

    @Inject(method = "extractOverlayMessage", at = @At("RETURN"))
    private void legends$restoreOverlay(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        ((InGameHudAccessor) this).legends$setOverlayMessage(legends$overlayBackup);
        legends$overlayBackup = null;
    }
}
