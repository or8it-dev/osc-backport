package dev.or8it.osc_backport.mixin;

import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.server.network.ServerCommonNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonNetworkHandler.class)
public abstract class ServerCommonNetworkHandlerMixin {

    @Shadow private boolean waitingForKeepAlive;
    @Shadow private long lastKeepAliveTime;

    @ModifyConstant(
            method = "baseTick",
            constant = @Constant(longValue = 15000L)
    )
    private long osc$extendServerKeepAlive(long original) {
        return 180000L;
    }

    @Inject(method = "onKeepAlive", at = @At("HEAD"), cancellable = true)
    private void osc$acceptAsyncKeepAlive(KeepAliveC2SPacket packet, CallbackInfo ci) {
        long id = packet.getId();
        if (this.waitingForKeepAlive && id == this.lastKeepAliveTime) {
            return; // Let vanilla handle its own scheduled KeepAlive normally
        }
        // Accept any async KeepAlive reply triggered by OSC-KeepAlive-Pumper (even when waitingForKeepAlive is false!)
        long age = Math.abs(System.currentTimeMillis() - id);
        if (age < 180000L) {
            this.waitingForKeepAlive = false;
            ci.cancel();
        }
    }
}
