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
        old.known.put("type", old.ids.contains("a"));
        assertTrue(old.known.get("type"));
        assertTrue(next.known.isEmpty());
        assertTrue(next.hiding);
        assertFalse(new ShaderParticles.Rules(next.ids, false).hiding);
        assertFalse(new ShaderParticles.Rules(ids, true).hiding);
    }
}
