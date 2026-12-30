package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import net.fabricmc.loader.api.FabricLoader;


/** Selection order shared by the 26.x targets. Only the matching target supplies the version pins. */
abstract class Performance26 extends PerformanceSelection {
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    Performance26() {
        super(PerformancePins.GAME);
    }

    record Arena(boolean notification, boolean budget, boolean iris) {}

    boolean supportsSlots() { return false; }
    Arena arena(boolean sodium) { return new Arena(false, false, false); }
    void selectExtra(FabricLoader loader) { /* Only Voxy and light pages need extra selection. */ }
    void selectCamera(PerformanceOptions plan) { /* No camera grid on 26.1.2. */ }

    @Override protected final void select(FabricLoader loader) {
        PerformanceOptions plan = PerformanceOptions.ACTIVE;
        boolean slots = supportsSlots();
        boolean sodium = supportsSodium();
        Arena arena = arena(sodium);
        boolean smoke = supportsSmoke(loader);
        boolean touch = supportsTouch();
        boolean skylight = supportsSkylight(loader);
        boolean readiness = supportsReadiness();

        selectExtra(loader);
        add(slots, "ShelfSlotsMixin", "CampfireSlotsMixin");
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(touch, "LivingStateMixin", "DrawnEntitiesMixin");
        add(skylight, "PacketLightMixin", "SkyLightMixin");
        add(readiness, "ChunkTrackerMixin");
        selectCamera(plan);
        add(smoke, "CampfireSmokeLightMixin");
        add(arena.notification(), "DrainNotifyMixin");
        add(arena.budget(), "DrainCountAccessor", "DrainBudgetMixin", "ArenaStrideAccessor");
        add(arena.iris(), "IrisMoveScopeMixin", "IrisGeometryMixin");
        add(plan.preload(), "ResourcePreloadMixin");
        logSelection();
        LOG.info("{} preload and camera options {}", PerformancePins.GAME, plan);
    }

    private static boolean supportsSodium() {
        return flag("sodium", true)
                && matches("sodium", PerformancePins.SODIUM.version(),
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer.class",
                    PerformancePins.SODIUM.buffers().nativeBuffer(),
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer$BufferReference.class",
                    PerformancePins.SODIUM.buffers().bufferReference());
    }

    private static boolean supportsSmoke(FabricLoader loader) {
        return flag("campfireSmokeLightFilter", true)
                && matches("lambdynlights", PerformancePins.SMOKE.lambVersion(),
                    "dev/lambdaurora/lambdynlights/LambDynLights.class",
                    PerformancePins.SMOKE.lambLights(),
                    "dev/lambdaurora/lambdynlights/engine/source/ParticleLightSourceBehavior.class",
                    "5F809BFBAC59E36DBDF22DC3A9F91F425553756B47AC895C9BB1CA167D25D387",
                    "dev/lambdaurora/lambdynlights/mixin/ParticleGroupMixin.class",
                    "5F460FA4C4BE07B9857B79DA7F7C1092379DD8EE3DDD6DA14F6E6A299A138CDA",
                    "dev/lambdaurora/lambdynlights/mixin/lightsource/ParticleMixin.class",
                    "EF7C7D8EC806F9E16D422DC9B1828F343C2AD07F79C488F5EF9FACC477B24DD2")
                && matches("minecraft", PerformancePins.GAME,
                    "net/minecraft/client/particle/Particle.class",
                    PerformancePins.SMOKE.particles().particle(),
                    "net/minecraft/client/particle/CampfireSmokeParticle.class",
                    "67CE9A5E255631D9736E83EB5D79EA95389DDE1983CFAAA440F37E647893AC3E",
                    "net/minecraft/client/particle/ParticleGroup.class",
                    PerformancePins.SMOKE.particles().particleGroup())
                && verifiedSmokeTick(loader);
    }

    private static boolean verifiedSmokeTick(FabricLoader loader) {
        var mod = loader.getModContainer("asyncparticles");
        if (mod.isEmpty()) return false;
        String version = mod.get().getMetadata().getVersion().getFriendlyString();
        if (!PerformancePins.ASYNC_VERSIONS.contains(version)) {
            LOG.warn("Skipping campfire light filter for unverified AsyncParticles {}", version);
            return false;
        }
        return matches("asyncparticles", version,
                    "fun/qu_an/minecraft/asyncparticles/client/core/particle/tick/TickParticleRecursiveAction.class",
                    "45E85276F1CF7B08ACC0793A6A7BE964F6AD512767EC487E8BF791B7AC95196D");
    }

    boolean supportsTouch() {
        return flag("touch", true)
                && matches("touch_n_motion", "1.0.5",
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "363A816E39A3B00DDBD74D70165C587B443E04A4A91715F87A1DA92D478E5867",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "228C0B1AEDC4C61A7E216AA63323298EEF999A47DD0E727AEAE58D5E2F64F247")
                && matches("minecraft", PerformancePins.GAME,
                    "net/minecraft/client/renderer/entity/state/LivingEntityRenderState.class",
                    "4FFDDE1A9B918A0A7FCB3F4951A82789CBF1AB1AEF297D9D49917A80DE7FFD96");
    }

    boolean replacesSkyScan(FabricLoader loader) {
        return loader.isModLoaded("scalablelux");
    }

    private boolean supportsSkylight(FabricLoader loader) {
        // ScalableLux replaces this scan on the two earlier targets.
        if (replacesSkyScan(loader)) {
            if (flag("skylight", true)) LOG.info("Sky light change left out: ScalableLux replaces that scan");
            return false;
        }
        return flag("skylight", true)
                && matches("minecraft", PerformancePins.GAME,
                    "net/minecraft/world/level/lighting/ChunkSkyLightSources.class",
                    "864A79485E08CF347286F81CF12A05FDF9F64A579AFE140E7CD854CFECC37229",
                    "net/minecraft/world/level/chunk/LevelChunk.class",
                    PerformancePins.CHUNKS.levelChunk(),
                    "net/minecraft/world/level/chunk/ChunkAccess.class",
                    PerformancePins.CHUNKS.chunkAccess());
    }

    private static boolean supportsReadiness() {
        return flag("readiness", true)
                && matches("sodium", PerformancePins.SODIUM.version(),
                    CHUNK + "map/ChunkTracker.class",
                    "4D213A5D14FC44A07F5AACCA9CF8E71E50ADB2BA96C788DCB0D3C0F6E728B3C4",
                    CHUNK + "map/ChunkStatus.class",
                    "263596654D95FD8692FD94DFDD547A32EF953C657B63E8D5B2AD3C62342B5ABD");
    }
}
