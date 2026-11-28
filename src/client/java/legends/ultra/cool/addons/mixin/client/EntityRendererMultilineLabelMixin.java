package legends.ultra.cool.addons.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import legends.ultra.cool.addons.util.CustomNameplateState;
import legends.ultra.cool.addons.util.MultilineLabelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMultilineLabelMixin<S extends EntityRenderState> {

    @Inject(method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void legends$cancelVanillaLabelWhenCustomNameplateIsActive(
            S state,
            PoseStack matrices,
            SubmitNodeCollector queue,
            CameraRenderState cameraRenderState,
            CallbackInfo ci
    ) {
        if (((CustomNameplateState) state).legends$getCustomNameplate() != null) {
            ci.cancel();
        }
    }

    @Inject(method = "submit", at = @At("TAIL"))
    private void legends$renderCustomNameplate(
            S state,
            PoseStack matrices,
            SubmitNodeCollector queue,
            CameraRenderState cameraRenderState,
            CallbackInfo ci
    ) {
        CustomNameplateState customState = (CustomNameplateState) state;
        MultilineLabelRenderer.render(
                customState.legends$getCustomNameText(),
                customState.legends$getCustomStatsText(),
                customState.legends$getCustomNameplatePos(),
                customState.legends$getHealth(),
                customState.legends$getMaxHealth(),
                matrices,
                queue,
                state.lightCoords
        );
    }
}
