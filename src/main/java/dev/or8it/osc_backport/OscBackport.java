package dev.or8it.osc_backport;

import net.fabricmc.api.ModInitializer;

public class OscBackport implements ModInitializer {
    @Override
    public void onInitialize() {
        KeepAlivePumper.init();
    }
}
