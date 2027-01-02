package com.qb20nh.cbbg;

/** Test double for CBBG's own setting on 26.3. Counts how often the float preparation asks for it. */
public final class CbbgClient {
    public enum Mode { DISABLED }

    private static int asked;

    private CbbgClient() {}

    public static Mode getEffectiveMode() {
        asked++;
        return Mode.DISABLED;
    }

    /** The count since the last call. */
    public static int takeAsked() {
        int count = asked;
        asked = 0;
        return count;
    }
}
