package com.itmecasey.arcfarming.forge;

import com.itmecasey.arcfarming.ArcFarming;
import com.itmecasey.arcfarming.DevHook;
import com.itmecasey.arcfarming.ModInfo;
import com.itmecasey.arcfarming.client.FarmClient;
import com.itmecasey.arcfarming.logic.Fields;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge entry point. All that is left here has no Barely Core counterpart: milk as a fluid and the trample event. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry(FMLJavaModLoadingContext context) {
        ForgeMod.enableMilkFluid(); // core-bypass: the Rancher's tank holds milk, which only the loader can switch on
        // core-bypass: Core has no farmland trample event
        BlockEvent.FarmlandTrampleEvent.BUS.addListener((BlockEvent.FarmlandTrampleEvent event) -> // core-bypass: Core has no farmland trample event
                event.getLevel() instanceof ServerLevel level && Fields.protects(level, event.getPos()));
        ArcFarming.init(FMLPaths.GAMEDIR.get());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FarmClient.init();
        }
        DevHook.install(FMLEnvironment.dist == Dist.CLIENT);
    }
}
