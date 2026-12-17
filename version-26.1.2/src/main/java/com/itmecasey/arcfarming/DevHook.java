package com.itmecasey.arcfarming;

/** Starts the self test or the showcase world when their environment variable is set. They only exist in -PdevTools builds. */
public final class DevHook {
    private DevHook() {
    }

    public static void install(boolean client) {
        try {
            if (System.getenv("ARCFARMING_SHOWCASE") != null) {
                Class.forName("com.itmecasey.arcfarming.dev.Showcase").getMethod("install", boolean.class).invoke(null, client);
            }
            if (System.getenv("MOD_SELFTEST") != null) {
                Class.forName("com.itmecasey.arcfarming.dev.SelfTest").getMethod("install").invoke(null);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The dev checks are not in this build (run with -PdevTools)", e);
        }
    }
}
