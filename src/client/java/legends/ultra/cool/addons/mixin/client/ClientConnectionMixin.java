package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.resource.ServerResourcePackCache;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import io.netty.channel.ChannelFutureListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ClientConnectionMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
    private void legends$captureResourcePackStatus(Packet<?> packet, CallbackInfo ci) {
        legends$captureResourcePackStatus(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V", at = @At("HEAD"))
    private void legends$captureResourcePackStatus(Packet<?> packet, ChannelFutureListener listener, CallbackInfo ci) {
        legends$captureResourcePackStatus(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void legends$captureResourcePackStatus(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        legends$captureResourcePackStatus(packet);
    }

    private void legends$captureResourcePackStatus(Packet<?> packet) {
        if (packet instanceof ServerboundResourcePackPacket statusPacket) {
            ServerResourcePackCache.onStatusSent(statusPacket);
        }
    }
}
