package com.qb20nh.cbbg;

/** Stand-in for the one CBBG call Modpack Patches makes with 1.5.1. */
public final class CbbgClient {
    public static boolean enabled;

    private CbbgClient() {}

    public static boolean isEnabled() {
        return enabled;
    }
}
