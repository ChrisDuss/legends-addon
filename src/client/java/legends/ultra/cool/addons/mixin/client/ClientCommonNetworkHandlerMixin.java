package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.resource.ServerResourcePackCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonNetworkHandlerMixin {
    @Shadow
    @Final
    protected Minecraft minecraft;

    @Shadow
    @Final
    protected Connection connection;

    @Inject(method = "handleResourcePackPush", at = @At("HEAD"), cancellable = true)
    private void legends$loadCachedServerResourcePack(ClientboundResourcePackPushPacket packet, CallbackInfo ci) {
        ServerResourcePackCache.onPackRequested(packet.id());

        PacketUtils.ensureRunningOnSameThread(
                packet,
                (ClientCommonPacketListener) (Object) this,
                minecraft.packetProcessor()
        );

        if (ServerResourcePackCache.tryHandle(packet, minecraft, connection)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleResourcePackPop", at = @At("HEAD"))
    private void legends$beginServerRequestedResourcePackRemoval(ClientboundResourcePackPopPacket packet, CallbackInfo ci) {
        ServerResourcePackCache.beginServerRequestedRemoval();
    }

    @Inject(method = "handleResourcePackPop", at = @At("RETURN"))
    private void legends$endServerRequestedResourcePackRemoval(ClientboundResourcePackPopPacket packet, CallbackInfo ci) {
        ServerResourcePackCache.endServerRequestedRemoval();
    }
}
