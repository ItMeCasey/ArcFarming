package com.itmecasey.arcfarming.neoforge;

import com.itmecasey.arcfarming.ArcFarming;
import com.itmecasey.arcfarming.ModInfo;
import com.itmecasey.arcfarming.client.FarmClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForgeMod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        NeoForgeMod.enableMilkFluid(); // core-bypass: the Rancher's tank holds milk, which only the loader can switch on
        // core-bypass: Core has no farmland trample event
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.FarmlandTrampleEvent event) -> { // core-bypass: Core has no farmland trample event
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level
                    && com.itmecasey.arcfarming.logic.Fields.protects(level, event.getPos())) {
                event.setCanceled(true);
            }
        });
        com.itmecasey.arcfarming.LoaderHooks.compostable = stack -> net.minecraft.world.level.block.ComposterBlock.getValue(stack) > 0; // core-bypass: Core has no compost table
        com.itmecasey.arcfarming.LoaderHooks.sidesChanged = (level, pos) -> level.invalidateCapabilities(pos); // core-bypass: Core has no capability invalidation
        ArcFarming.init(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            FarmClient.init();
        }
        com.itmecasey.arcfarming.DevHook.install(FMLEnvironment.getDist() == Dist.CLIENT);
    }
}
