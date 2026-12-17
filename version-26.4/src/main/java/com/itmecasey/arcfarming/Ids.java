package com.itmecasey.arcfarming;

import net.minecraft.resources.Identifier;

/**
 * Identifiers for code that other mods load while the game is still starting, such as recipe viewer plugins. Touching
 * {@link ModContent} there, even for its id helper, builds blocks before the registries are open and crashes the game.
 */
public final class Ids {
    private Ids() {
    }

    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, path);
    }
}
