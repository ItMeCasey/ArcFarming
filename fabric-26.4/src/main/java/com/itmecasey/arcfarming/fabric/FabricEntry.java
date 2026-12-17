package com.itmecasey.arcfarming.fabric;

import com.itmecasey.arcfarming.ArcFarming;
import com.itmecasey.arcfarming.DevHook;
import com.itmecasey.arcfarming.LoaderHooks;
import com.itmecasey.arcfarming.ModInfo;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluids;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric entry point. Fabric has no milk fluid, so the Rancher's is registered here (through Core). */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        BarelyCoreFluid milk = BarelyCoreFluids.registerWithoutBucket(ModInfo.ID, "milk", 0xF4F4F4);
        LoaderHooks.milk = () -> milk.source().get();
        ArcFarming.init(FabricLoader.getInstance().getGameDir());
        DevHook.install(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT);
    }
}
