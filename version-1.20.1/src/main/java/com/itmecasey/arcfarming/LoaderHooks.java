package com.itmecasey.arcfarming;

import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** What a loader's entry point fills in, where the loaders differ and Barely Core has nothing for it. */
public final class LoaderHooks {
    /** The fluid the Rancher milks into. NeoForge and Forge have one under vanilla's name; Fabric brings its own. */
    public static Supplier<Fluid> milk = () -> BuiltInRegistries.FLUID.get(ResourceLocation.tryBuild("minecraft", "milk"));
    /** Called when a machine's sided access changed, for a loader that caches what a block exposes. */
    public static BiConsumer<Level, BlockPos> sidesChanged = (level, pos) -> {
    };

    private LoaderHooks() {
    }
}
