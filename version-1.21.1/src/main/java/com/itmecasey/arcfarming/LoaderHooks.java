package com.itmecasey.arcfarming;

import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.material.Fluid;

/** What a loader's entry point fills in, where the loaders differ and Barely Core has nothing for it. */
public final class LoaderHooks {
    /** The fluid the Rancher milks into. NeoForge and Forge have one under vanilla's name; Fabric brings its own. */
    public static Supplier<Fluid> milk = () -> BuiltInRegistries.FLUID.get(ResourceLocation.withDefaultNamespace("milk"));
    /** What a composter takes. NeoForge keeps it in a data map, which packs can add to. */
    @SuppressWarnings("deprecation") // deprecated on NeoForge only, which sets its own
    public static Predicate<ItemStack> compostable = stack -> ComposterBlock.COMPOSTABLES.containsKey(stack.getItem());
    /** Called when a machine's sided access changed, for a loader that caches what a block exposes. */
    public static BiConsumer<Level, BlockPos> sidesChanged = (level, pos) -> {
    };

    private LoaderHooks() {
    }
}
