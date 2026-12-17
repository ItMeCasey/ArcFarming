package com.itmecasey.arcfarming.fabric;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.client.FarmClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FarmClient.init();
        // 1.21.1 draws a block solid unless it is told otherwise; NeoForge and Forge read this from the models
        // core-bypass: Core has no block render layer registration
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModContent.blocks().values().toArray(Block[]::new));
    }
}
