package com.evirapo.diversityofcritters.client.locomotion;

public final class LocomotionDebugFlags {

    static volatile boolean overlay;
    static volatile boolean bypass;
    static volatile boolean captureOnce;

    static volatile boolean pin;

    private LocomotionDebugFlags() {
    }

    public static boolean pin() {
        return pin;
    }

    public static boolean overlay() {
        return overlay;
    }

    public static boolean bypass() {
        return bypass;
    }

    public static boolean capturing() {
        return overlay || captureOnce;
    }
}
