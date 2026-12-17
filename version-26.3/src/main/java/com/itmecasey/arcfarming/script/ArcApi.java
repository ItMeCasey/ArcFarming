package com.itmecasey.arcfarming.script;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Rules;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * What scripts see as {@code ArcFarming}: events and read-only values. Recipes and loot tables are datapack JSON, so scripts
 * add and remove them with their own recipe events.
 */
public final class ArcApi {
    /** Reads the running world; the game code installs it while a server runs. */
    public interface Reader {
        Map<String, Object> machineAt(String dimension, int x, int y, int z);

        Map<String, Object> fenceAt(String dimension, int x, int y, int z);
    }

    private static volatile Reader reader;

    /** Which scripts this object was handed to; their listeners are dropped together on reload. */
    private final String owner;

    ArcApi(String owner) {
        this.owner = owner;
    }

    public static void read(Reader r) {
        reader = r;
    }

    /** Events: planted, harvested, ranched, bred, separated. */
    public void on(String event, Consumer<ScriptEvents.Event> listener) {
        ScriptEvents.on(owner, event, listener);
    }

    /** Drops the listeners these scripts registered. */
    public void clearListeners() {
        ScriptEvents.clear(owner);
    }

    /** Every machine, with its FE capacity, base FE figure, slots, tank size and base field size. */
    public Map<String, Map<String, Integer>> machines() {
        Map<String, Map<String, Integer>> out = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            Map<String, Integer> values = new LinkedHashMap<>();
            values.put("capacity", kind.capacity);
            values.put("power", kind.power);
            values.put("slots", kind.slots);
            values.put("tank", kind.tank);
            values.put("size", Rules.size(kind.area, 0));
            out.put(kind.id, values);
        }
        return out;
    }

    /** The side length of a machine's field with a Range chip tier of 0 to 5. */
    public int fieldSize(String machine, int rangeTier) {
        for (Kind kind : Kind.values()) {
            if (kind.id.equals(machine)) {
                return Rules.size(kind.area, rangeTier);
            }
        }
        throw new IllegalArgumentException("ArcFarming: unknown machine " + machine);
    }

    /**
     * The machine at a position: kind, energy, capacity, size, running, tank, tankCapacity, penCap, fuelMode, chips. Null when
     * none is loaded there.
     */
    public Map<String, Object> machineAt(String dimension, int x, int y, int z) {
        Reader r = reader;
        return r == null ? null : r.machineAt(dimension, x, y, z);
    }

    /** The fence post at a position: energy, capacity, spans, running. Null when none is loaded there. */
    public Map<String, Object> fenceAt(String dimension, int x, int y, int z) {
        Reader r = reader;
        return r == null ? null : r.fenceAt(dimension, x, y, z);
    }
}
