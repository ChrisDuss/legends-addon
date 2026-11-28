package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.resource.ServerResourcePackCache;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackLoadFeedback;
import net.minecraft.client.resources.server.ServerPackManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(DownloadedPackSource.class)
public abstract class ServerResourcePackLoaderMixin {
    @Shadow
    @Final
    private static PackLoadFeedback LOG_ONLY_FEEDBACK;

    @Shadow
    PackLoadFeedback packFeedback;

    @Shadow
    @Final
    ServerPackManager manager;

    @Inject(method = "popPack", at = @At("HEAD"))
    private void legends$onServerResourcePackRemoved(UUID id, CallbackInfo ci) {
        ServerResourcePackCache.onPackRemoved(id);
    }

    @Inject(method = "popAll", at = @At("HEAD"))
    private void legends$onAllServerResourcePacksRemoved(CallbackInfo ci) {
        ServerResourcePackCache.onAllPacksRemoved();
    }

    @Inject(method = "cleanupAfterDisconnect", at = @At("HEAD"), cancellable = true)
    private void legends$onServerResourcePackLoaderCleared(CallbackInfo ci) {
        if (ServerResourcePackCache.shouldPreserveOnClientDisconnect()) {
            ServerResourcePackCache.packsToRemoveOnClientDisconnect().forEach(id ->
                    ((DownloadedPackSource) (Object) this).popPack(id)
            );
            packFeedback = LOG_ONLY_FEEDBACK;
            manager.resetPromptStatus();
            ci.cancel();
            return;
        }

        ServerResourcePackCache.onAllPacksRemoved();
    }
}
