package com.itmecasey.arcfarming;

import java.util.ArrayList;
import java.util.List;

/** What the mod registers, by name. Readable while the mod starts, before blocks and items may be built. */
public final class Names {
    public static final List<String> MACHINES = List.of("planter", "harvester", "rancher", "breeder", "mob_separator",
            "hydro_pylon", "bio_reactor", "drone_dock");
    public static final List<String> BLOCKS = blocks();
    public static final List<String> ITEMS = items();
    public static final List<String> SOUNDS = List.of("planter", "harvester", "rancher", "breeder", "mob_separator",
            "hydro_pylon", "bio_reactor", "drone_dock", "fence", "wand");

    private Names() {
    }

    private static List<String> blocks() {
        List<String> names = new ArrayList<>(MACHINES);
        names.add("fence_emitter");
        names.add("arc_barrier");
        return List.copyOf(names);
    }

    private static List<String> items() {
        List<String> names = new ArrayList<>(MACHINES);
        names.addAll(List.of("fence_emitter", "livestock_wand", "empty_bio_fuel_canister", "bio_fuel_canister",
                "fertilizer_pellet", "replant_upgrade", "magnet_upgrade", "guide_book", "harvester_drone"));
        return List.copyOf(names);
    }
}
