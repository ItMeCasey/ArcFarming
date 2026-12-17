package com.itmecasey.arcfarming;

/** The numbers behind the machines: field sizes, tick intervals and power costs by chip tier. No Minecraft classes. */
public final class Rules {
    private static final int[] FIELD = {3, 7, 9, 11, 13, 15};
    private static final int[] RANCH = {5, 7, 9, 11, 13, 15};
    private static final int[] PEN = {5, 7, 9, 9, 11, 11};
    private static final int[] PYLON = {9, 11, 13, 15, 17, 17};
    private static final int[] INTERVAL = {20, 14, 10, 7, 5, 2};
    /** Seconds the Hydration Station takes to till its whole area, by speed tier. */
    private static final int[] TILL_SECONDS = {15, 12, 10, 8, 6, 4};
    private static final int[] SPEED_COST = {0, 30, 50, 75, 110, 150};
    private static final int[] RANGE_COST = {0, 20, 35, 50, 75, 100};

    private Rules() {
    }

    public enum Area { FIELD, RANCH, PEN, PYLON, NONE }

    private static int tier(int tier) {
        return Math.max(0, Math.min(5, tier));
    }

    /** Side length of the square a machine works in, always odd. */
    public static int size(Area area, int rangeTier) {
        int t = tier(rangeTier);
        return switch (area) {
            case FIELD -> FIELD[t];
            case RANCH -> RANCH[t];
            case PEN -> PEN[t];
            case PYLON -> PYLON[t];
            case NONE -> 1;
        };
    }

    /** Blocks the Hydration Station tills each second. */
    public static int tillPerSecond(int speedTier, int size) {
        int seconds = TILL_SECONDS[tier(speedTier)];
        return (size * size + seconds - 1) / seconds;
    }

    public static int interval(int speedTier) {
        return INTERVAL[tier(speedTier)];
    }

    /** FE for one operation (or one tick, for machines that draw per tick). */
    public static int cost(int base, int rangeTier, int speedTier, int fortuneTier, int multiplierPercent) {
        long percent = 100L + RANGE_COST[tier(rangeTier)] + SPEED_COST[tier(speedTier)];
        long cost = base * percent / 100 + (fortuneTier > 0 ? 50 : 0);
        return (int) (cost * multiplierPercent / 100);
    }
}
