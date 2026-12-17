package com.itmecasey.arcfarming;

import net.minecraft.resources.ResourceLocation;

/**
 * Identifiers for code that other mods load while the game is still starting, such as recipe viewer plugins. Touching
 * {@link ModContent} there, even for its id helper, builds blocks before the registries are open and crashes the game.
 */
public final class Ids {
    private Ids() {
    }

    public static ResourceLocation of(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, path);
    }
}
