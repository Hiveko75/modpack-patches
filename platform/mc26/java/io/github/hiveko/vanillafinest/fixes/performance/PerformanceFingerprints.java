package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Set;

/** Class hashes shared only by targets that explicitly select the same verified group. */
final class PerformanceFingerprints {
    private PerformanceFingerprints() {}

    record Chunks(String levelChunk, String chunkAccess) {}
    record Sodium(String version, Buffers buffers) {}
    record Smoke(String lambVersion, String lambLights, Particles particles) {}
    record Slots(Set<String> versions, Managers managers, BlockEntities entities) {}
    record Arena(String sharedArena, String bufferArena, String aggregator, String renderRegion) {}
    record Iris(String version, String mixinRenderRegion) {}

    record Buffers(String nativeBuffer, String bufferReference) {
        static final Buffers MC26_1_2_AND_26_2 = new Buffers(
                "95FE96D3E351C4EA48225A9EA3096A8AC22D098717DAB7A559D145530FE37ABC",
                "2FD3B9180DF380D3E005473A583F9F8B9878F802603675E3F0A267FFBD24EC1A");
        static final Buffers MC26_3_AND_26_4_1 = new Buffers(
                "419C84CB96AA10D98CE53D2AC226271D63FC6378FD3E50C8166F776559D991EC",
                "8E731AA85448457ABD0504BF77E33DFBAA8A0523957725DB2C7A02AA43131E8A");
    }

    record Particles(String particle, String particleGroup) {
        static final Particles MC26_2_TO_26_4_1 = new Particles(
                "8A81CDA4AAD5F54EA153FC35EDB287166819B2D2809501359902C00FCCF71798",
                "B07F25E264D8B0A0F2C6B664909BE297EDAAD3F6E008D615189B301E374851CC");
    }

    record Managers(String shelf, String campfire) {
        static final Managers BBE_1_5_1_AND_1_5_2 = new Managers(
                "317FB28E43647471DD32D054E1699692F089159F925A76AB3C3944D03CD2C740",
                "A9CBAD38BFEAF2A22A7CB05AA91932F87F98CF134C349D3084FAAC7C1348AD00");
    }

    record BlockEntities(String nonNullList, String shelf, String campfire) {
        static final BlockEntities MC26_2_AND_26_3 = new BlockEntities(
                "36BB78E4CF5FBA028647B8A11F27FBC302CFC7B4F3B3196959B875931B79493C",
                "5FBCE38CEC9059118E40F2F7D3AD7DC267827EE63E52534CFE35A9A34183B9E7",
                "23965733553196DD5E4A5D01E75DE355B35B776AA4A976C32800740B38CD9E89");
    }
}
