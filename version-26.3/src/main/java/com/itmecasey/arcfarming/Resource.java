package com.itmecasey.arcfarming;

import com.itmecasey.barelycore.api.gui.FaceState;

/** What a machine face can be configured for, each on its own. */
public enum Resource {
    ITEMS, ENERGY, FLUID;

    public boolean appliesTo(Kind kind) {
        return switch (this) {
            case ITEMS -> kind.slots > 0;
            case ENERGY -> true;
            case FLUID -> kind.tank > 0;
        };
    }

    /** What a face can do for this resource, in the order a click cycles through; the first is the default. */
    public FaceState[] states(Kind kind) {
        return switch (this) {
            case ITEMS -> new FaceState[] {FaceState.BOTH, FaceState.IMPORT, FaceState.EXPORT, FaceState.BLOCKED};
            case ENERGY -> new FaceState[] {kind == Kind.REACTOR ? FaceState.EXPORT : FaceState.IMPORT, FaceState.BLOCKED};
            case FLUID -> new FaceState[] {FaceState.BOTH, FaceState.BLOCKED};
        };
    }
}
