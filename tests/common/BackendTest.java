package io.github.hiveko.vanillafinest.fixes.voxy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BackendTest {
    @Test
    void deviceChangePreservesEarlierDecisionAndLabel() {
        var before = VoxyDisabler.backend();
        try {
            VoxyDisabler.deviceCreated(true, "Vulkan");
            var first = VoxyDisabler.backend();
            VoxyDisabler.deviceCreated(false, "OpenGL");
            var second = VoxyDisabler.backend();
            assertTrue(first.nonOpenGl());
            assertEquals("Vulkan", first.name());
            assertFalse(second.nonOpenGl());
            assertEquals("OpenGL", second.name());
        } finally {
            VoxyDisabler.deviceCreated(before.nonOpenGl(), before.name());
        }
    }
}
