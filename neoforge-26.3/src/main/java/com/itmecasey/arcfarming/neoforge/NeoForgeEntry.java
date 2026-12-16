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
        ArcFarming.init(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            FarmClient.init();
        }
        if (System.getenv("ARCFARMING_SHOWCASE") != null) {
            try {
                Class.forName("com.itmecasey.arcfarming.neoforge.dev.Showcase").getMethod("install", boolean.class)
                        .invoke(null, FMLEnvironment.getDist() == Dist.CLIENT);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("ARCFARMING_SHOWCASE is set but the showcase is not in this build (run with -PdevTools)", e);
            }
        }
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.arcfarming.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
