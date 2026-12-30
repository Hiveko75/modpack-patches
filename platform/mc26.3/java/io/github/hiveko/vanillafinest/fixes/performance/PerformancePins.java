package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PerformanceFingerprints.*;
import java.util.Set;

/** Verified versions and class fingerprints for 26.3. */
final class PerformancePins {
    private PerformancePins() {}

    static final String GAME = "26.3";
    static final Chunks CHUNKS = new Chunks(
            "2E2723F0BDA14E4132AF8A3CD0874762EB16DA07DCE5275229B972C078C3F63A",
            "267D279E1665787CEC813AFF89F105406DD30C5C27DFC71C39868BD6BB566032");
    static final Sodium SODIUM = new Sodium("0.9.3-beta.1+mc26.3", Buffers.MC26_3_AND_26_4_1);
    static final Smoke SMOKE = new Smoke("4.13.1+26.3",
            "E736D9ACB5BD898828EA418392792EC92FF0DB73C220EA97366E368E07FA78A5",
            Particles.MC26_2_TO_26_4_1);
    static final Set<String> ASYNC_VERSIONS = Set.of("26.3.5.1-alpha.1");

    static final Slots SLOTS = new Slots(Set.of("1.5.1+mc26.3", "1.5.2+mc26.3"),
            Managers.BBE_1_5_1_AND_1_5_2,
            BlockEntities.MC26_2_AND_26_3);

    static final String TOUCH = "1.0.5";
    static final Arena ARENA = new Arena(
            "589F7518CE9A78975845DBE0919ED52642092DBBB8ED575D98A464251F166824",
            "041A03125847A1C6B54B5FF38364976DCC517BE5DBAA79620763522DC426E976",
            "51B3C15069502CB434A7AD110673BA6C062DE8DFC98BBD8BDEC30DF28D603D5E",
            "81C03765DC66AC52291DEB8041AE2F188CF98662CD6E7963DF4E3BBA317C45E6");
    static final Iris IRIS = new Iris("1.11.7+mc26.3",
            "7B9553CEAB9A5C32D50188F3F5BB75A62454072BCC8F6BE3C0F16D34FD66B08E");
}
