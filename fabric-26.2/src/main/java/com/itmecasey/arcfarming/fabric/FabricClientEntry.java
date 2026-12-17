package com.itmecasey.arcfarming.fabric;

import com.itmecasey.arcfarming.client.FarmClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FarmClient.init();
    }
}
