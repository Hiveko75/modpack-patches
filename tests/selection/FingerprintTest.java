package io.github.hiveko.vanillafinest.fixes.performance;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class FingerprintTest extends SelectionFixture {
    // SHA-256 of the three UTF-8 bytes "abc".
    private static final String ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
    private static final String[] RELEASED = {"first.class", ABC, "second.class", ABC};
    private static final String[] ALTERNATE = {"alternate.class", ABC};

    @BeforeEach
    void restoreChecks() {
        useRealChecks();
    }

    @Test
    void everyClassMustExistAndMatchTheExpectedVersion() throws IOException {
        assertFalse(PerformanceChecks.matches("example", "1", RELEASED));
        var mod = installMod("example", "1");
        var first = Files.writeString(config.resolve("first"), "abc");
        when(mod.findPath("first.class")).thenReturn(Optional.of(first));
        assertFalse(PerformanceChecks.matches("example", "1", RELEASED));
        var second = Files.writeString(config.resolve("second"), "abc");
        when(mod.findPath("second.class")).thenReturn(Optional.of(second));
        assertFalse(PerformanceChecks.matches("example", "2", RELEASED));
        assertTrue(PerformanceChecks.matches("example", "1", RELEASED));
        Files.writeString(second, "changed");
        assertFalse(PerformanceChecks.matches("example", "1", RELEASED));
        Files.delete(second);
        assertFalse(PerformanceChecks.matches("example", "1", RELEASED));
    }

    @Test
    void everyListedVersionNeedsTheSameClasses() throws IOException {
        var versions = Set.of("1", "2");
        var file = Files.writeString(config.resolve("shared"), "abc");
        for (String version : versions) {
            var mod = installMod("example", version);
            assertFalse(PerformanceChecks.matches("example", versions, RELEASED));
            when(mod.findPath("first.class")).thenReturn(Optional.of(file));
            when(mod.findPath("second.class")).thenReturn(Optional.of(file));
            assertTrue(PerformanceChecks.matches("example", versions, RELEASED));
        }
        var other = installMod("example", "3");
        when(other.findPath("first.class")).thenReturn(Optional.of(file));
        when(other.findPath("second.class")).thenReturn(Optional.of(file));
        assertFalse(PerformanceChecks.matches("example", versions, RELEASED));
    }

    @Test
    void alternateBuildCanWinOrFallBackToCompleteRelease() throws IOException {
        var mod = installMod("example", "1");
        var candidate = Files.writeString(config.resolve("candidate"), "abc");
        when(mod.findPath("alternate.class")).thenReturn(Optional.of(candidate));
        assertTrue(PerformanceChecks.matchesEither("example", "1", RELEASED, ALTERNATE));
        assertFalse(PerformanceChecks.matchesEither("example", "2", RELEASED, ALTERNATE));
        Files.writeString(candidate, "different");
        assertFalse(PerformanceChecks.matchesEither("example", "1", RELEASED, ALTERNATE));
        var file = Files.writeString(config.resolve("released"), "abc");
        when(mod.findPath("first.class")).thenReturn(Optional.of(file));
        when(mod.findPath("second.class")).thenReturn(Optional.of(file));
        assertTrue(PerformanceChecks.matchesEither("example", "1", RELEASED, ALTERNATE));
        Files.delete(candidate);
        assertTrue(PerformanceChecks.matchesEither("example", "1", RELEASED, ALTERNATE));
        when(mod.findPath("alternate.class")).thenReturn(Optional.empty());
        assertTrue(PerformanceChecks.matchesEither("example", "1", RELEASED, ALTERNATE));
    }
}
