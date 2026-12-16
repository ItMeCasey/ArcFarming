package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Menus;
import com.itmecasey.arcfarming.ModInfo;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;

public final class FarmClient {
    private FarmClient() {
    }

    public static void init() {
        BarelyCoreClient.screen(Menus.MACHINE, MachineScreen::new);
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.tick(FieldOverlay::tick);
    }
}
