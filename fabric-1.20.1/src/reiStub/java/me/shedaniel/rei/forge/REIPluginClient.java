package me.shedaniel.rei.forge;

/**
 * Compile-only stand-in. The shared REI plugin carries NeoForge's annotation, which REI's Fabric build for 1.21.1 does not
 * have; on Fabric the plugin is found through its rei_client entrypoint. This class is never put in the jar.
 */
public @interface REIPluginClient {
}
