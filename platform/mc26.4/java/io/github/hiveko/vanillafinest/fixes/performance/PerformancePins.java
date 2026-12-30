package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PerformanceFingerprints.*;
import java.util.Set;

/** Verified versions and class fingerprints for 26.4.1. */
final class PerformancePins {
    private PerformancePins() {}

    static final String GAME = "26.4.1";
    static final Chunks CHUNKS = new Chunks(
            "026DB1FFCD2AE2B0367E656BA404B664929D222F1126C2647AB32E1FC7B2F0DA",
            "626BF78A7E436DCA2506F1BFBB67F41855679A6F119121B4847D521C5043EE5D");
    static final Sodium SODIUM = new Sodium("0.9.4+mc26.4", Buffers.MC26_3_AND_26_4_1);
    static final Smoke SMOKE = new Smoke("4.14.1+26.4",
            "DABCD2F43291F56E656325C92776DFE45B53A029985DD905505953B663AE34CA",
            Particles.MC26_2_TO_26_4_1);
    static final Set<String> ASYNC_VERSIONS = Set.of("26.4.5.1-alpha.1", "26.4.5.1-alpha.2");

    static final Slots SLOTS = new Slots(Set.of("1.5.1+mc26.4", "1.5.2+mc26.4"),
            Managers.BBE_1_5_1_AND_1_5_2,
            new BlockEntities(
                    "610078F666EBE96F08832ECA6D0FE86816898BB5DCF47F1E2C931F28164F6518",
                    "75DAAE8C3AD3CC90E519542797B45C37975DD8A9DCDD2D6F57F2C5E4F9945CBF",
                    "A4D6B23D9872129A5A5D2F5639415EB018363FE82DE666F11F34772A0D075124"));

    static final String TOUCH = "1.0.5+26.4";
    static final Arena ARENA = new Arena(
            "5AC877C5F8EC0EC2892F3529A995CA5A46150A178DBDBDE5D46C8345C5FD192F",
            "6D358C863C5290E59F279AAC213FC0115F3B64AA92DD809C2AF25DBDBD16E013",
            "9A8CF18017BA7958FF6C685BAEB132CC9F247BC51B72895A39007111355B337B",
            "9685D9F741DFE97EA93B23AEDA207F0BFD160D70DA8414D03EBCCB87B0532B02");
    static final Iris IRIS = new Iris("1.12.5+mc26.4.1",
            "AB7462ED891A0BB407379D10A0CDC374C3E9DCA2A4FAF0242601C51FDBC042C3");
}
