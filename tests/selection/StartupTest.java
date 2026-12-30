package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class StartupTest extends SelectionFixture {
    @Test
    void startupGatesRejectMissingOrMismatchedGameAndDisabledPatches() {
        when(loader.getModContainer("minecraft")).thenReturn(Optional.empty());
        expect(start(), false, "NativeBufferMixin", "ResourcePreloadMixin");
        installMod("minecraft", "unknown");
        expect(start(), false, "NativeBufferMixin", "ResourcePreloadMixin");
        installMod("minecraft", PerformancePins.GAME);
        option("enabled", false);
        expect(start(), false, "NativeBufferMixin", "ResourcePreloadMixin");
        option("enabled", true);
        when(loader.isModLoaded("vf_frame_trials")).thenReturn(true);
        expect(start(), false, "NativeBufferMixin", "ResourcePreloadMixin");
        when(loader.isModLoaded("vf_frame_trials")).thenReturn(false);
        expect(start(), true, "NativeBufferMixin", "ResourcePreloadMixin");
    }

    @Test
    void verifiedDefaultsSelectOnlyApplicableHooks() {
        var plugin = start();
        expect(plugin, true, "CampfireSmokeLightMixin", "ChunkTrackerMixin", "NativeBufferMixin",
                "LivingStateMixin", "DrawnEntitiesMixin", "PacketLightMixin", "SkyLightMixin");
        expect(plugin, !PerformancePins.GAME.equals("26.1.2"), "ShelfSlotsMixin", "CampfireSlotsMixin",
                "CameraSectionsMixin", "SectionCenterAccessor");
        expect(plugin, false, "VoxelIngestMixin");
    }

    @Test
    void nativeBufferAndReadinessHaveIndependentSwitches() {
        option("nativeBuffer", false);
        var plugin = start();
        expect(plugin, false, "NativeBufferMixin");
        expect(plugin, true, "ChunkTrackerMixin");
        option("nativeBuffer", true);
        option("readiness", false);
        plugin = start();
        expect(plugin, true, "NativeBufferMixin");
        expect(plugin, false, "ChunkTrackerMixin");
        rejected.add("sodium");
        option("readiness", true);
        expect(start(), false, "NativeBufferMixin", "ChunkTrackerMixin");
    }

    @Test
    void smokeRequiresBothLightAndTickCompatibility() {
        when(loader.getModContainer("asyncparticles")).thenReturn(Optional.empty());
        expect(start(), false, "CampfireSmokeLightMixin");
        installMod("asyncparticles", "unverified");
        expect(start(), false, "CampfireSmokeLightMixin");
        for (String version : PerformancePins.ASYNC_VERSIONS) {
            installMod("asyncparticles", version);
            expect(start(), true, "CampfireSmokeLightMixin");
        }
        rejected.add("asyncparticles");
        expect(start(), false, "CampfireSmokeLightMixin");
        rejected.clear();
        rejected.add("lambdynlights");
        expect(start(), false, "CampfireSmokeLightMixin");
        rejected.clear();
        option("campfireSmokeLightFilter", false);
        expect(start(), false, "CampfireSmokeLightMixin");
    }

    @Test
    void scalableLuxAndLocalTogglesDoNotAffectOtherPatches() {
        when(loader.isModLoaded("scalablelux")).thenReturn(true);
        boolean newer = PerformancePins.GAME.equals("26.3") || PerformancePins.GAME.equals("26.4.1");
        expect(start(), newer, "SkyLightMixin", "PacketLightMixin");
        option("skylight", false);
        option("touch", false);
        var plugin = start();
        expect(plugin, false, "SkyLightMixin", "PacketLightMixin", "LivingStateMixin", "DrawnEntitiesMixin");
        expect(plugin, true, "ChunkTrackerMixin");
    }

    @Test
    void unsupportedGameDisablesPreloadingAndCamera() {
        rejected.add("minecraft");
        var plan = PerformanceOptions.read();
        assertFalse(plan.preload());
        assertFalse(plan.cameraSections());
        assertFalse(plan.flightClasses());
        rejected.clear();
        option("cameraSections", false);
        option("flightClasses", false);
        option("terrainPipelines", false);
        option("skyFadePipelines", false);
        option("fxaaPreload", false);
        plan = PerformanceOptions.read();
        assertFalse(plan.cameraSections());
        assertFalse(plan.preload());
    }
}
