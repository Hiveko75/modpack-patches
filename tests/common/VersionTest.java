package io.github.hiveko.vanillafinest.fixes;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class VersionTest {
    @Test
    void wildcardBoundaries() {
        assertTrue(ModuleCheck.matchesVersion("*", "beta"));
        assertTrue(ModuleCheck.matchesVersion("4.05, 4.06", "4.6-fabric"));
        assertTrue(ModuleCheck.matchesVersion("1.11.*", "1.11.0003+build"));
        assertFalse(ModuleCheck.matchesVersion("1.11.*", "1.111.3"));
        assertFalse(ModuleCheck.matchesVersion("1.11.*", "1.11"));
        assertFalse(ModuleCheck.matchesVersion(" ,4.05", "4.6"));
    }

    @Test
    void numericPrefix() {
        for (String value : new String[]{"", ".4", "v4.0", "1", "01.004", "1.11.9"}) {
            assertEquals(value, ModuleCheck.numberPart(value));
        }
        assertEquals("4.6", ModuleCheck.plain(ModuleCheck.numberPart("4.06-beta")));
        assertEquals("1.11", ModuleCheck.numberPart("1.11.*"));
        assertEquals("1", ModuleCheck.numberPart("1..2"));
        assertEquals("1", ModuleCheck.numberPart("1."));
        String longVersion = "1.".repeat(50000) + "0";
        assertEquals(longVersion, ModuleCheck.numberPart(longVersion + "+mc"));
    }
}
