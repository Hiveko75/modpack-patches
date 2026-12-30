package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PerformanceFingerprints.*;
import java.util.Set;

/** Verified versions and class fingerprints for 26.2. */
final class PerformancePins {
    private PerformancePins() {}

    static final String GAME = "26.2";
    static final Chunks CHUNKS = new Chunks(
            "5D5D2D1EEEADED3FF42AC00C6C177E1962156D277D75C2B23F1CDEE0DADF42E4",
            "E105198E160EDABA51F5C2D22B6A1F473DCAAEE10EE2141F772BDDF33BC4B49E");
    static final Sodium SODIUM = new Sodium("0.9.1+mc26.2", Buffers.MC26_1_2_AND_26_2);
    static final Smoke SMOKE = new Smoke("4.12.5+26.2",
            "CFCE2A7A3F4CFCCA7E344436C5DB8920A0D6C4E2BA5E6FA54A849CB0AB69513E",
            Particles.MC26_2_TO_26_4_1);
    static final Set<String> ASYNC_VERSIONS = Set.of("26.2.5.1-alpha.1");

    static final Slots SLOTS = new Slots(Set.of("1.4.0+mc26.2"),
            new Managers(
                    "5749B50AA321DA3AF17881FBE69EDAA74B0E9D2968ED181E0B5A3D9084D27579",
                    "A306595BDC2887D99EBB33F02B6461058738941EC0A5548174DC64F645E13447"),
            BlockEntities.MC26_2_AND_26_3);
}
