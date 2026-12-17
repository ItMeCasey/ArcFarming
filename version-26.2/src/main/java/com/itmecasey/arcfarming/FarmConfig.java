package com.itmecasey.arcfarming;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.util.function.Supplier;

public final class FarmConfig {
    public static Supplier<Integer> powerPercent = () -> 100;
    public static Supplier<Integer> maxPenCap = () -> 128;
    public static Supplier<Integer> defaultPenCap = () -> 20;
    public static Supplier<Integer> maxTreeBlocks = () -> 512;
    public static Supplier<Integer> fenceSpan = () -> 16;
    public static Supplier<Integer> fencePower = () -> 5;
    public static Supplier<Boolean> bookOnFirstJoin = () -> true;

    private FarmConfig() {
    }

    public static void register() {
        BarelyCoreConfigs.Builder b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, "arcfarming-common.toml");
        powerPercent = b.comment("Every machine's FE cost, as a percent of the default.").define("powerPercent", 100, 0, 1000);
        maxPenCap = b.comment("Highest Pen Capacity a Breeder can be set to.").define("maxPenCap", 128, 1, 1024);
        defaultPenCap = b.comment("Pen Capacity of a newly placed Breeder.").define("defaultPenCap", 20, 1, 1024);
        maxTreeBlocks = b.comment("Most logs and leaves cut as one tree.").define("maxTreeBlocks", 512, 16, 8192);
        fenceSpan = b.comment("Longest distance between two linked fence posts, in blocks.").define("fenceSpan", 16, 2, 64);
        fencePower = b.comment("FE a tick for each fence span.").define("fencePower", 5, 0, 10000);
        bookOnFirstJoin = b.comment("Give every player the guide book once.").define("bookOnFirstJoin", true);
        b.register();
    }
}
