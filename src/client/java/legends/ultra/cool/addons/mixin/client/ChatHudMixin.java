package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.hud.widget.CooldownDisplay;
import legends.ultra.cool.addons.hud.widget.otherTypes.BetterDialogueWidget;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatHudMixin {
    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD")
    )
    private void legends$captureCooldownMessage(
            Component message,
            MessageSignature signatureData,
            GuiMessageSource source,
            GuiMessageTag indicator,
            CallbackInfo ci
    ) {
        boolean serverMessage = source == GuiMessageSource.SYSTEM_SERVER;
        boolean triggeredCooldown = CooldownDisplay.captureChatMessage(message, serverMessage);
        if (triggeredCooldown) {
            return;
        }

        if (!BetterDialogueWidget.isEnabledGlobal()) return;
        if (!BetterDialogueWidget.isNpcMessage(message)) return;

        BetterDialogueWidget.captureNpcMessage(message);
    }
}
