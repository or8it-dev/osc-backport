package dev.or8it.osc_backport;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.packet.s2c.common.KeepAliveS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class KeepAlivePumper {
    private static MinecraftServer activeServer;
    private static ScheduledExecutorService executor;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            activeServer = server;
            executor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "OSC-KeepAlive-Pumper");
                t.setDaemon(true);
                return t;
            });

            // Every 5 seconds, flush a KeepAlive packet directly to every player's Netty channel
            executor.scheduleAtFixedRate(() -> {
                MinecraftServer srv = activeServer;
                if (srv == null || !srv.isRunning()) {
                    return;
                }
                long now = System.currentTimeMillis();
                for (ServerPlayerEntity player : srv.getPlayerManager().getPlayerList()) {
                    try {
                        if (player.networkHandler != null && player.networkHandler.isConnectionOpen()) {
                            // Writing directly to ClientConnection is thread-safe in Netty
                            // and resets the vanilla client's 30-second ReadTimeoutHandler!
                            player.networkHandler.sendPacket(new KeepAliveS2CPacket(now));
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }, 5L, 5L, TimeUnit.SECONDS);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            activeServer = null;
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
        });
    }
}
