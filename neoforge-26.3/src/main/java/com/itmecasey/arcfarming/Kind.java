package com.itmecasey.arcfarming;

import com.itmecasey.arcfarming.Rules.Area;

/** The eight machines that share one block entity: their area, slots, power and tank. */
public enum Kind {
    PLANTER("planter", Area.FIELD, 18, 100_000, 40, 0),
    HARVESTER("harvester", Area.FIELD, 27, 100_000, 60, 0),
    RANCHER("rancher", Area.RANCH, 18, 150_000, 80, 8_000),
    BREEDER("breeder", Area.PEN, 18, 80_000, 50, 0),
    SEPARATOR("mob_separator", Area.PEN, 0, 50_000, 30, 0),
    PYLON("hydro_pylon", Area.PYLON, 2, 60_000, 20, 16_000),
    REACTOR("bio_reactor", Area.NONE, 18, 250_000, 40, 12_000),
    DOCK("drone_dock", Area.FIELD, 9, 40_000, 15, 0);

    public final String id;
    public final Area area;
    public final int slots;
    public final int capacity;
    /** FE an operation; FE a tick for the pylon and the dock; FE made a tick for the reactor. */
    public final int power;
    public final int tank;

    Kind(String id, Area area, int slots, int capacity, int power, int tank) {
        this.id = id;
        this.area = area;
        this.slots = slots;
        this.capacity = capacity;
        this.power = power;
        this.tank = tank;
    }
}
