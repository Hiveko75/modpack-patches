package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class BulkPreloadTest extends SelectionFixture {
    @Test
    void bulkPassCanRunWithoutSodiumUnlessLegacyExtraOwnsTheScan() {
        option("flightClasses", false);
        option("terrainPipelines", false);
        option("fxaaPreload", false);
        installMod("cbbg", "1.5.0+mc26.3-fabric");
        assertFalse(PerformanceOptions.read().preload());
        option("cbbgAll", true);
        var plan = PerformanceOptions.read();
        assertTrue(plan.cbbgAll());
        assertTrue(plan.preload());
        assertFalse(plan.floatPass());
        assertFalse(plan.terrain());
        var extra = installMod("vf_frame_trials_extra", "fixture");
        assertTrue(PerformanceOptions.read().cbbgAll());
        when(extra.findPath("io/github/hiveko/frametrials/mixin/VoxelIngestMixin.class"))
                .thenReturn(Optional.of(config));
        assertFalse(PerformanceOptions.read().preload());
    }

    @Test
    void unverifiedIrisDisablesTerrainButKeepsIndependentFxaa() {
        installMod("iris", "fixture");
        installMod("presentation-tweaks", "fixture");
        assertTrue(PerformanceOptions.read().terrain());
        rejected.add("iris");
        var plan = PerformanceOptions.read();
        assertFalse(plan.terrain());
        assertTrue(plan.fxaaPreload());
    }
}
