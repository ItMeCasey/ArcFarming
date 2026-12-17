package com.itmecasey.arcfarming.script;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Events scripts listen to: {@code planted}, {@code harvested}, {@code ranched}, {@code bred} and {@code separated}. A listener
 * that throws is logged as one line and skipped.
 */
public final class ScriptEvents {
    public static final Set<String> NAMES = Set.of("planted", "harvested", "ranched", "bred", "separated");

    private static final Logger LOG = Logger.getLogger("arcfarming");

    private record Listener(String owner, String name, Consumer<Event> call) {
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    /**
     * What a listener receives. {@code subject} is the block id (planted, harvested) or the animal's type id (ranched, bred,
     * separated); the position is the block for field events and the machine for animal events.
     */
    public record Event(String name, String dimension, int x, int y, int z, String subject, int count) {
    }

    private ScriptEvents() {
    }

    static void on(String owner, String name, Consumer<Event> listener) {
        if (!NAMES.contains(name)) {
            throw new IllegalArgumentException("ArcFarming: unknown event " + name
                    + ", use one of planted, harvested, ranched, bred, separated");
        }
        LISTENERS.add(new Listener(owner, name, listener));
    }

    /** Drops the listeners one kind of script registered, so that a reload does not stack them. */
    public static void clear(String owner) {
        LISTENERS.removeIf(listener -> listener.owner().equals(owner));
    }

    /** Cheap when nobody listens, so that the game code can skip collecting the values. */
    public static boolean heard(String name) {
        return !LISTENERS.isEmpty() && LISTENERS.stream().anyMatch(listener -> listener.name().equals(name));
    }

    public static void fire(Event event) {
        for (Listener listener : LISTENERS) {
            if (listener.name().equals(event.name())) {
                try {
                    listener.call().accept(event);
                } catch (RuntimeException | LinkageError e) {
                    LOG.warning("Arc Farming: a script listener for " + event.name() + " failed: " + e);
                }
            }
        }
    }
}
