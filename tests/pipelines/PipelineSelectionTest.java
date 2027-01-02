package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PipelineSelectionTest extends SelectionFixture {
    @Test
    void pipelinePilotsAreOffByDefaultOnlyOn26_2() {
        installMod("presentation-tweaks", "fixture");
        var plan = PerformanceOptions.read();
        boolean enabled = !PerformancePins.GAME.equals("26.2");
        assertEquals(enabled, plan.terrain());
        assertEquals(enabled, plan.fxaaPreload());
        assertFalse(plan.floatPass());
        assertTrue(plan.cameraSections());
    }

    @Test
    void floatAndFxaaFailuresLeaveTerrainEnabled() {
        option("terrainPipelines", true);
        option("fxaaPreload", true);
        installMod("cbbg", "26.3".equals(PerformancePins.GAME) ? "1.5.0+mc26.3-fabric" : "fixture");
        installMod("presentation-tweaks", "fixture");
        var plan = PerformanceOptions.read();
        assertTrue(plan.terrain());
        assertTrue(plan.floatPass());
        assertTrue(plan.fxaaPreload());
        rejected.add("cbbg");
        assertFalse(PerformanceOptions.read().floatPass());
        option("fxaaPreload", false);
        plan = PerformanceOptions.read();
        assertFalse(plan.fxaaPreload());
        assertTrue(plan.terrain());
    }

    @Test
    void rejectedSodiumDoesNotCancelIndependentPreloads() {
        option("terrainPipelines", true);
        option("fxaaPreload", true);
        installMod("presentation-tweaks", "fixture");
        rejected.add("sodium");
        var plan = PerformanceOptions.read();
        assertFalse(plan.terrain());
        assertFalse(plan.floatPass());
        assertTrue(plan.fxaaPreload());
        assertTrue(plan.flightClasses());
        assertTrue(plan.preload());
    }

    @Test
    void slotsRequireBothTheSwitchAndVerifiedClasses() {
        rejected.add("betterblockentities");
        expect(start(), false, "ShelfSlotsMixin", "CampfireSlotsMixin");
        rejected.clear();
        option("bbeSlots", false);
        expect(start(), false, "ShelfSlotsMixin", "CampfireSlotsMixin");
        option("bbeSlots", true);
        var plugin = start();
        expect(plugin, true, "ShelfSlotsMixin", "CampfireSlotsMixin");
        var empty = new ClassNode();
        assertFalse(plugin.applyLayout("ShelfSlotsMixin", empty));
        assertFalse(plugin.applyLayout("CampfireSlotsMixin", empty));
        assertTrue(empty.methods.isEmpty());
    }

    @Test
    void legacyExtraPreventsOnlyItsOwnHook() {
        var extra = installMod("vf_frame_trials_extra", "fixture");
        when(extra.findPath("io/github/hiveko/frametrials/mixin/VoxelIngestMixin.class"))
                .thenReturn(Optional.of(config));
        when(extra.findPath("io/github/hiveko/frametrials/mixin/LightCloneMixin.class"))
                .thenReturn(Optional.of(config));
        installMod("voxy", "fixture");
        var plugin = start();
        expect(plugin, false, "VoxelIngestMixin", "LightMapMixin", "LightCloneMixin", "LightCopyMixin");
        expect(plugin, true, "ChunkTrackerMixin", "CameraSectionsMixin");
    }
}
