package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class OwnershipTest extends SelectionFixture {
    @Test
    void lightHooksRequireVerifiedGameClassesEvenWithCompatibleInjectionPoint() {
        expect(start(), true, "LightMapMixin", "LightCloneMixin", "LightCopyMixin");
        rejected.add("minecraft");
        expect(start(), false, "LightMapMixin", "LightCloneMixin", "LightCopyMixin");
    }

    @Test
    void nativeMotionAndPresentationHooksDisableOnlyTheirDuplicates() {
        var motion = installMod("touch_n_motion", "fixture");
        when(motion.findPath("strm/touchnmotion/fabric/MotionStartup.class")).thenReturn(Optional.of(config));
        var presentation = installMod("presentation-tweaks", "fixture");
        var legacy = PerformanceOptions.read();
        assertTrue(legacy.skyFade());
        assertTrue(legacy.fxaaPreload());
        when(presentation.findPath("io/github/hiveko/presentationtweaks/skyfade/TerrainFadePreload.class"))
                .thenReturn(Optional.of(config));
        when(presentation.findPath("io/github/hiveko/presentationtweaks/mixin/fxaa/FxaaPreloadMixin.class"))
                .thenReturn(Optional.of(config));
        var owned = PerformanceOptions.read();
        assertFalse(owned.skyFade());
        assertFalse(owned.fxaaPreload());
        assertTrue(owned.terrain());
        var plugin = start();
        expect(plugin, false, "LivingStateMixin", "DrawnEntitiesMixin");
        expect(plugin, true, "ChunkTrackerMixin");
    }

    private static void withShippedModuleList(Runnable checks) throws Exception {
        // The isolated test classpath has no resources. Use the list this version ships.
        var shipped = new Properties();
        try (var in = Files.newBufferedReader(
                Path.of("platform", "mc26.4", "resources", "modpack-patches.modules.properties"))) {
            shipped.load(in);
        }
        var spec = ModuleCheck.class.getDeclaredField("spec");
        spec.setAccessible(true);
        var before = spec.get(null);
        spec.set(null, shipped);
        try {
            checks.run();
        } finally {
            spec.set(null, before);
        }
    }

    @Test
    void officialCbbgPreparesFloatsOnlyInTheVersionThatWasRead() throws Exception {
        rejected.add("cbbg");
        withShippedModuleList(() -> {
            // Only the number counts, as for every entry of the list. Test versions of 1.5.1 are accepted too.
            for (String version : new String[]{"1.5.1+mc26.4-fabric", "1.5.1", "1.5.1-beta.1+mc26.4-fabric"}) {
                installMod("cbbg", version);
                assertTrue(PerformanceOptions.read().floatPass(), version);
            }
            for (String version : new String[]{"1.5.0+mc26.4-fabric", "1.5.2+mc26.4-fabric", "1.5.10", "1.5.1.1", "1.5"}) {
                installMod("cbbg", version);
                assertFalse(PerformanceOptions.read().floatPass(), version);
            }
        });
    }

    @Test
    void officialCbbgNeedsVerifiedTerrainOrHazeWork() throws Exception {
        rejected.add("cbbg");
        rejected.add("sodium");
        installMod("cbbg", "1.5.1+mc26.4-fabric");
        withShippedModuleList(() -> {
            assertFalse(PerformanceOptions.read().floatPass());
            installMod("atmospherics", "fixture");
            assertTrue(PerformanceOptions.read().floatPass());
            option("airHazePipeline", false);
            assertFalse(PerformanceOptions.read().floatPass());
        });
    }

    @Test
    void hazeAloneCanRequestFloatPreloadWithNativeCbbgApi() {
        option("terrainPipelines", false);
        option("skyFadePipelines", false);
        option("fxaaPreload", false);
        option("flightClasses", false);
        installMod("atmospherics", "fixture");
        var cbbg = installMod("cbbg", "fixture");
        rejected.add("cbbg");
        assertFalse(PerformanceOptions.read().floatPass());
        when(cbbg.findPath("com/qb20nh/cbbg/compat/PipelineWarmUp.class")).thenReturn(Optional.of(config));
        var plan = PerformanceOptions.read();
        assertTrue(plan.airHaze());
        assertTrue(plan.floatPass());
        assertTrue(plan.preload());
        rejected.add("atmospherics");
        plan = PerformanceOptions.read();
        assertFalse(plan.airHaze());
        assertFalse(plan.floatPass());
        assertFalse(plan.preload());
    }
}
