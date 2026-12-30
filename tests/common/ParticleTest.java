package io.github.hiveko.vanillafinest.fixes.shaders;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;

class ParticleTest {
    @Test
    void lateWorkerCannotChangeNewRules() {
        var ids = new HashSet<>(Set.of("a"));
        var old = new ShaderParticles.Rules(ids, true);
        ids.clear();
        var next = new ShaderParticles.Rules(Set.of("b"), true);
        assertNull(next.cached("type"));
        assertFalse(next.remember("type", "a"));
        assertTrue(old.remember("type", "a"));
        assertTrue(old.cached("type"));
        assertFalse(next.cached("type"));
        assertTrue(next.hides("b"));
        assertFalse(new ShaderParticles.Rules(Set.of("b"), false).hides("b"));
        assertFalse(new ShaderParticles.Rules(ids, true).hiding);
    }
}
