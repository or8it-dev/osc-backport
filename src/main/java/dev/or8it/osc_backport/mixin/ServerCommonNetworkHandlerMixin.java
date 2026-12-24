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
        return 180000L; // 3 minutes server-side grace period
    }

    @Inject(method = "onKeepAlive", at = @At("HEAD"), cancellable = true)
    private void osc$acceptAsyncKeepAlive(KeepAliveC2SPacket packet, CallbackInfo ci) {
        // Accept any recent KeepAlive reply sent in response to OSC-KeepAlive-Pumper
        if (this.waitingForKeepAlive && packet.getId() != this.lastKeepAliveTime) {
            long age = Math.abs(System.currentTimeMillis() - packet.getId());
            if (age < 180000L) {
                this.waitingForKeepAlive = false;
                ci.cancel();
            }
        }
    }
}
