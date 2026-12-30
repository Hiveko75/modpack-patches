package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Optional;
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
