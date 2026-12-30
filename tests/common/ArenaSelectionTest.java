package io.github.hiveko.vanillafinest.fixes.performance;

import org.junit.jupiter.api.Test;

class ArenaSelectionTest extends SelectionFixture {
    @Test
    void drainAndIrisSwitchesAreIndependent() {
        option("sodiumDrainNotify", false);
        option("sodiumDrainBudget", false);
        var plugin = start();
        expect(plugin, false, "DrainNotifyMixin", "DrainCountAccessor", "DrainBudgetMixin", "ArenaStrideAccessor");
        expect(plugin, true, "IrisMoveScopeMixin", "IrisGeometryMixin");

        option("irisBatchGuard", false);
        expect(start(), false, "IrisMoveScopeMixin", "IrisGeometryMixin");
        option("sodiumDrainBudget", true);
        plugin = start();
        expect(plugin, true, "DrainCountAccessor", "DrainBudgetMixin", "ArenaStrideAccessor");
        expect(plugin, false, "DrainNotifyMixin", "IrisGeometryMixin");
    }

    @Test
    void failedIrisDoesNotDisableVerifiedSodiumHooks() {
        rejected.add("iris");
        var plugin = start();
        expect(plugin, true, "DrainNotifyMixin", "DrainBudgetMixin", "NativeBufferMixin");
        expect(plugin, false, "IrisMoveScopeMixin", "IrisGeometryMixin");
        rejected.clear();
        option("sodium", false);
        plugin = start();
        expect(plugin, false, "NativeBufferMixin", "DrainNotifyMixin", "DrainCountAccessor",
                "DrainBudgetMixin", "ArenaStrideAccessor", "IrisMoveScopeMixin", "IrisGeometryMixin");
        expect(plugin, true, "ChunkTrackerMixin");
    }

    @Test
    void voxyIsExclusiveToTheVerified263Target() {
        installMod("voxy", "fixture");
        expect(start(), PerformancePins.GAME.equals("26.3"), "VoxelIngestMixin");
        rejected.add("voxy");
        expect(start(), false, "VoxelIngestMixin");
        rejected.clear();
        option("voxy", false);
        expect(start(), false, "VoxelIngestMixin");
    }
}
