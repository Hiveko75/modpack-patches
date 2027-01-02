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
    void contrailsModulesAcceptOnlyVerifiedReleases() throws java.io.IOException {
        for (String game : new String[]{"26.3", "26.4"}) {
            var versions = new java.util.Properties();
            var file = java.nio.file.Path.of("platform", "mc" + game, "resources", "modpack-patches.modules.properties");
            try (var input = java.nio.file.Files.newInputStream(file)) {
                versions.load(input);
            }
            for (String suffix : new String[]{"", ".players", ".model", ".pipelines", ".snapcount"}) {
                String allowed = versions.getProperty("elytratrails" + suffix);
                assertTrue(ModuleCheck.matchesVersion(allowed, "1.6.12-" + game));
                assertEquals(game.equals("26.4"), ModuleCheck.matchesVersion(allowed, "1.6.13-26.4.1"));
                assertFalse(ModuleCheck.matchesVersion(allowed, "1.6.14-26.4.1"));
            }
        }
    }

    @Test
    void waterSkyGoesByTheIrisVersionNumberOn264Only() throws java.io.IOException {
        for (String game : new String[]{"1.21.1", "1.21.11", "26.1.2", "26.2", "26.3", "26.4"}) {
            var versions = new java.util.Properties();
            var file = java.nio.file.Path.of("platform", "mc" + game, "resources", "modpack-patches.modules.properties");
            try (var input = java.nio.file.Files.newInputStream(file)) {
                versions.load(input);
            }
            String allowed = versions.getProperty("iris.watersky");
            assertEquals(game.equals("26.4"), allowed != null, game);
            if (allowed != null) {
                for (String same : new String[]{"1.12.5", "1.12.5+mc26.4.1", "1.12.5-beta.1+mc26.4.1"}) {
                    assertTrue(ModuleCheck.matchesVersion(allowed, same), same);
                }
                for (String other : new String[]{"1.12.4+mc26.4", "1.12.6+mc26.4.1", "1.12.50", "1.12"}) {
                    assertFalse(ModuleCheck.matchesVersion(allowed, other), other);
                }
            }
        }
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
