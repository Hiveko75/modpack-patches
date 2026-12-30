package io.github.hiveko.vanillafinest.fixes.shaders;

import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtmosphereRulesTest {
    private static final String NETHER = "vf_atmosphere:nether_haze";
    private static final String END = "vf_atmosphere:end_haze";
    private static final String RING = "vf_atmosphere:rain_ring";
    private static final String PLAIN_RING = "vf_atmosphere:rain_ring_plain";

    @Test
    void atmosphereDrawsAfterShadersAndUsesPerPackExclusions() {
        assertEquals("", ShaderParticles.defaultIds(true));
        String rules = ShaderParticles.defaultByPack(true);
        assertTrue(ShaderParticles.packIds("Mellow.zip", rules).isEmpty());
        var excluded = Set.of(NETHER, END, "minecraft:rain", RING, PLAIN_RING);
        assertEquals(excluded, ShaderParticles.packIds("Eclipse.zip", rules));
        assertEquals(excluded, ShaderParticles.packIds("BLISS Unstable", rules));
        assertEquals(Set.of(NETHER, "minecraft:rain", RING, PLAIN_RING),
                ShaderParticles.packIds("Complementary Unbound", rules));
        assertEquals(Set.of(NETHER), ShaderParticles.packIds("Unbound + Euphoria", rules));
    }

    @Test
    void fallbackHidesHazeAndRetainsRainRules() {
        assertEquals(Set.of(NETHER, END, "vf_atmosphere:overworld_haze", "vf_atmosphere:overworld_mist"),
                Set.of(ShaderParticles.defaultIds(false).split(",")));
        assertEquals(Set.of("minecraft:rain", RING, PLAIN_RING),
                ShaderParticles.packIds("Bliss", ShaderParticles.defaultByPack(false)));
    }

    @Test
    void explicitRulesCanReplaceOrDisableTheDefaults() {
        assertTrue(ShaderParticles.packIds("Eclipse", "").isEmpty());
        assertEquals(Set.of("minecraft:rain", END),
                ShaderParticles.packIds("Eclipse", "Eclipse=rain;!Mellow=" + END));
    }
}
