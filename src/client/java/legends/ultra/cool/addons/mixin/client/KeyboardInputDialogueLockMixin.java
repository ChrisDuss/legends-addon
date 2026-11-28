package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.hud.widget.otherTypes.BetterDialogueWidget;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputDialogueLockMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void legends$lockDialogueMovement(CallbackInfo ci) {
        boolean consumedSpace = BetterDialogueWidget.handleSpaceDialogueAction(this.keyPresses.jump());
        if (!BetterDialogueWidget.shouldLockPlayerInput()) {
            if (consumedSpace) {
                this.keyPresses = withoutJump(this.keyPresses);
            }
            return;
        }

        this.keyPresses = Input.EMPTY;
        this.moveVector = Vec2.ZERO;
    }

    private static Input withoutJump(Input input) {
        if (input == null) {
            return Input.EMPTY;
        }

        return new Input(
                input.forward(),
                input.backward(),
                input.left(),
                input.right(),
                false,
                input.shift(),
                input.sprint()
        );
    }
}
