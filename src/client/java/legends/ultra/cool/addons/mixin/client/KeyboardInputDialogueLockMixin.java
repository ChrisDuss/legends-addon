package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.hud.widget.otherTypes.BetterDialogueWidget;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputDialogueLockMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void legends$lockDialogueMovement(CallbackInfo ci) {
        boolean consumedSpace = BetterDialogueWidget.handleSpaceDialogueAction(this.playerInput.jump());
        if (!BetterDialogueWidget.shouldLockPlayerInput()) {
            if (consumedSpace) {
                this.playerInput = withoutJump(this.playerInput);
            }
            return;
        }

        this.playerInput = PlayerInput.DEFAULT;
        this.movementVector = Vec2f.ZERO;
    }

    private static PlayerInput withoutJump(PlayerInput input) {
        if (input == null) {
            return PlayerInput.DEFAULT;
        }

        return new PlayerInput(
                input.forward(),
                input.backward(),
                input.left(),
                input.right(),
                false,
                input.sneak(),
                input.sprint()
        );
    }
}
