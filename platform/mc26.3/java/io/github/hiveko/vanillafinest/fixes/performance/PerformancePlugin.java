package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceOptions.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceOptions.flag;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.MixinPlugin;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * 26.3 client config only: the performance patches of the newer game version, bound to the 26.3 pack's own mod
 * versions and class files. Delegate the existing Modpack Patches modules unchanged.
 */
public final class PerformancePlugin extends MixinPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";
    private final Set<String> selected = new LinkedHashSet<>();
    private static final String BBE = "betterblockentities/client/render/immediate/blockentity/manager/SpecialBlockEntityManager$";
    private static final String SODIUM = "0.9.3-beta.1+mc26.3";
    private static final String ARENA = "net/caffeinemc/mods/sodium/client/gpu/arena/";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    // This tick class is the same file as in the alphas of the newer game version the filter was verified with.
    private static boolean verifiedSmokeTick() {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("asyncparticles");
        if (mod.isEmpty()) return false;
        String version = mod.get().getMetadata().getVersion().getFriendlyString();
        if (!"26.3.5.1-alpha.1".equals(version)) {
            LOG.warn("Skipping campfire light filter for unverified AsyncParticles {}", version);
            return false;
        }
        return matches("asyncparticles", version,
                    "fun/qu_an/minecraft/asyncparticles/client/core/particle/tick/TickParticleRecursiveAction.class",
                    "45E85276F1CF7B08ACC0793A6A7BE964F6AD512767EC487E8BF791B7AC95196D");
    }

    @Override public void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("vf_frame_trials")) {
            LOG.info("Performance patches disabled while Frame Trials is installed.");
            return;
        }
        var game = loader.getModContainer("minecraft").orElse(null);
        if (game == null || !"26.3".equals(game.getMetadata().getVersion().getFriendlyString())) return;
        if (!Boolean.parseBoolean(FixesSettings.get("performance.enabled", "true").trim())) return;

        PerformanceOptions plan = PerformanceOptions.ACTIVE;
        boolean slots = supportsSlots();
        boolean sodium = supportsSodium();
        boolean notify = flag("sodiumDrainNotify", true);
        boolean budget = flag("sodiumDrainBudget", true);
        boolean iris = flag("irisBatchGuard", true);
        boolean verified = supportsDrainHooks(sodium, notify, budget, iris);
        boolean layout = supportsBatchLayout(iris, verified);
        boolean irisBatches = supportsIrisBatches(iris, layout);
        boolean smoke = supportsSmoke();
        boolean touch = supportsTouch();
        boolean skylight = supportsSkylight();
        boolean readiness = supportsReadiness();

        boolean voxy = supportsVoxy(loader);

        add(voxy, "VoxelIngestMixin");
        add(slots, "ShelfSlotsMixin", "CampfireSlotsMixin");
        // A switch of its own under the Sodium one, so this change can be compared alone: off, everything else stays.
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(touch, "LivingStateMixin", "DrawnEntitiesMixin");
        add(skylight, "PacketLightMixin", "SkyLightMixin");
        add(readiness, "ChunkTrackerMixin");
        add(plan.cameraSections(), "CameraSectionsMixin", "SectionCenterAccessor");
        add(smoke, "CampfireSmokeLightMixin");
        add(verified && notify, "DrainNotifyMixin");
        add(verified && budget, "DrainCountAccessor", "DrainBudgetMixin");
        add(verified && budget, "ArenaStrideAccessor");
        add(irisBatches, "IrisMoveScopeMixin", "IrisGeometryMixin");
        add(plan.preload(), "ResourcePreloadMixin");
        LOG.info("26.3 performance mixins selected {}", selected);
        LOG.info("26.3 preload and camera options {}", plan);
    }

    private static boolean supportsSlots() {
        return flag("bbeSlots", true) && matches("betterblockentities", "1.5.1+mc26.3",
                BBE + "ShelfManager.class", "317FB28E43647471DD32D054E1699692F089159F925A76AB3C3944D03CD2C740",
                BBE + "CampfireManager.class", "A9CBAD38BFEAF2A22A7CB05AA91932F87F98CF134C349D3084FAAC7C1348AD00")
                && matches("minecraft", "26.3",
                "net/minecraft/core/NonNullList.class", "36BB78E4CF5FBA028647B8A11F27FBC302CFC7B4F3B3196959B875931B79493C",
                "net/minecraft/world/level/block/entity/ShelfBlockEntity.class",
                "5FBCE38CEC9059118E40F2F7D3AD7DC267827EE63E52534CFE35A9A34183B9E7",
                "net/minecraft/world/level/block/entity/CampfireBlockEntity.class",
                "23965733553196DD5E4A5D01E75DE355B35B776AA4A976C32800740B38CD9E89");
    }

    private static boolean supportsSodium() {
        return flag("sodium", true)
                && matches("sodium", SODIUM,
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer.class",
                    "419C84CB96AA10D98CE53D2AC226271D63FC6378FD3E50C8166F776559D991EC",
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer$BufferReference.class",
                    "8E731AA85448457ABD0504BF77E33DFBAA8A0523957725DB2C7A02AA43131E8A");
    }

    private static boolean supportsDrainHooks(boolean sodium, boolean notify, boolean budget, boolean iris) {
        return sodium && (notify || budget || iris) && matches("sodium", SODIUM,
                    ARENA + "SharedBufferArena.class",
                    "589F7518CE9A78975845DBE0919ED52642092DBBB8ED575D98A464251F166824",
                    ARENA + "RegionAllocatorHandle.class",
                    "F81D47A9E5DFBADCC59171FD2018A4CEE06FEFED76B3086723CEC4376A2E386E",
                    ARENA + "BufferArena.class",
                    "041A03125847A1C6B54B5FF38364976DCC517BE5DBAA79620763522DC426E976",
                    ARENA + "DefragmentingBufferArena.class",
                    "DA00254F0BAA3C756600A0D21B42688B74746A35CBD37BCA8E15BAB7F4533ABE",
                    ARENA + "ArenaAggregator.class",
                    "51B3C15069502CB434A7AD110673BA6C062DE8DFC98BBD8BDEC30DF28D603D5E",
                    ARENA + "ArenaAggregator$DefragBudget.class",
                    "532AB2C67A90D9E626F20018AE601E5676D45D4ABDD6833A57668608FEEE0CBC");
    }

    private static boolean supportsBatchLayout(boolean iris, boolean verified) {
        return verified && iris && matches("sodium", SODIUM,
                    ARENA + "ArenaAggregator$DataType.class", "9C84E56F6C9F85EBDCF292B6E9D73E3C2C58E4CDD9E5C8330A450CF547FF51D3",
                    ARENA + "BufferSegment.class", "07C0348BF9CFCE04958C34BBEE3BED9888B6FC581C64DAA0D5BB2FA2201076AA",
                    ARENA + "AllocatorBase.class", "97C6C3B1C99BE5CC309CEB3E738373166F727AEFB406B07D1EF9A98EFAB59973");
    }

    private static boolean supportsIrisBatches(boolean iris, boolean layout) {
        return iris && layout
                && matches("iris", "1.11.7+mc26.3",
                    "net/irisshaders/iris/compat/sodium/mixin/MixinRenderRegion.class", "7B9553CEAB9A5C32D50188F3F5BB75A62454072BCC8F6BE3C0F16D34FD66B08E",
                    "net/irisshaders/iris/mixinterface/ShadowRenderRegion.class", "6F3C9B03B8BF431AF8687DDF1A1D09B2B66EDBCB7DC4BF24F755F800073C5F4C")
                && matches("sodium", SODIUM,
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion.class", "81C03765DC66AC52291DEB8041AE2F188CF98662CD6E7963DF4E3BBA317C45E6",
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion$1.class", "76AD3374574BD6F8148C07D0D43B5B4A5B006A2E7FA064BF4544D641DAEB9F1C",
                    "net/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage.class", "41649493F9868E172C97916C3D12A5CEBCF254507816BC6688899EFCA15582AA",
                    "net/caffeinemc/mods/sodium/client/gpu/device/batch/MultiDrawBatch.class", "AE460CC7B5D6D9BE12990740FA6036B524911E8558C79A9102E76D3D8B65C1F4",
                    "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class", "0F16663D97DB3EB5D6F99F0A9F358C01792EAC16479F3CA8167D9942D5CAF6DD");
    }

    private static boolean supportsSmoke() {
        return flag("campfireSmokeLightFilter", true)
                && matches("lambdynlights", "4.13.1+26.3",
                    "dev/lambdaurora/lambdynlights/LambDynLights.class",
                    "E736D9ACB5BD898828EA418392792EC92FF0DB73C220EA97366E368E07FA78A5",
                    "dev/lambdaurora/lambdynlights/engine/source/ParticleLightSourceBehavior.class",
                    "5F809BFBAC59E36DBDF22DC3A9F91F425553756B47AC895C9BB1CA167D25D387",
                    "dev/lambdaurora/lambdynlights/mixin/ParticleGroupMixin.class",
                    "5F460FA4C4BE07B9857B79DA7F7C1092379DD8EE3DDD6DA14F6E6A299A138CDA",
                    "dev/lambdaurora/lambdynlights/mixin/lightsource/ParticleMixin.class",
                    "EF7C7D8EC806F9E16D422DC9B1828F343C2AD07F79C488F5EF9FACC477B24DD2")
                && matches("minecraft", "26.3",
                    "net/minecraft/client/particle/Particle.class",
                    "8A81CDA4AAD5F54EA153FC35EDB287166819B2D2809501359902C00FCCF71798",
                    "net/minecraft/client/particle/CampfireSmokeParticle.class",
                    "67CE9A5E255631D9736E83EB5D79EA95389DDE1983CFAAA440F37E647893AC3E",
                    "net/minecraft/client/particle/ParticleGroup.class",
                    "B07F25E264D8B0A0F2C6B664909BE297EDAAD3F6E008D615189B301E374851CC")
                && verifiedSmokeTick();
    }

    private static boolean supportsTouch() {
        return flag("touch", true)
                && matches("touch_n_motion", "1.0.5",
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "363A816E39A3B00DDBD74D70165C587B443E04A4A91715F87A1DA92D478E5867",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "FC4BA369D9EE815B957E9107F86F61C8D350711BE53CCC9A6EFF07208D3D5E79");
    }

    private static boolean supportsSkylight() {
        return flag("skylight", true)
                && matches("minecraft", "26.3",
                    "net/minecraft/world/level/lighting/ChunkSkyLightSources.class",
                    "864A79485E08CF347286F81CF12A05FDF9F64A579AFE140E7CD854CFECC37229",
                    "net/minecraft/world/level/chunk/LevelChunk.class",
                    "2E2723F0BDA14E4132AF8A3CD0874762EB16DA07DCE5275229B972C078C3F63A",
                    "net/minecraft/world/level/chunk/ChunkAccess.class",
                    "267D279E1665787CEC813AFF89F105406DD30C5C27DFC71C39868BD6BB566032");
    }

    private static boolean supportsReadiness() {
        return flag("readiness", true)
                && matches("sodium", SODIUM,
                    CHUNK + "map/ChunkTracker.class",
                    "4D213A5D14FC44A07F5AACCA9CF8E71E50ADB2BA96C788DCB0D3C0F6E728B3C4",
                    CHUNK + "map/ChunkStatus.class",
                    "263596654D95FD8692FD94DFDD547A32EF953C657B63E8D5B2AD3C62342B5ABD");
    }

    private static boolean supportsVoxy(FabricLoader loader) {
        return flag("voxy", true) && loader.isModLoaded("voxy") && !PerformanceOptions.legacyExtra()
                && matches("voxy", "0.2.20-beta",
                    "me/cortex/voxy/common/world/service/VoxelIngestService.class",
                    "2DF55927019DBE440D4605E7D2AA9C6C4AEC1F3ACA167EC61AD936735BB3F0E5")
                && matches("minecraft", "26.3",
                    "net/minecraft/world/level/lighting/LevelLightEngine.class",
                    "4C3D60552B9A224207DE0E873151B9F092B6BED1E37B32D343FC04F638754AA9");
    }

    private void add(boolean enabled, String... names) {
        if (enabled) java.util.Collections.addAll(selected, names);
    }

    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (!mixin.startsWith(PREFIX)) return super.shouldApplyMixin(target, mixin);
        return selected.contains(mixin.substring(PREFIX.length()));
    }

    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (!mixin.startsWith(PREFIX)) {
            super.postApply(target, node, mixin, info);
            return;
        }
        String name = mixin.substring(PREFIX.length());
        boolean applied = switch (name) {
            case "IrisGeometryMixin" -> IrisHooks.install(node);
            case "ShelfSlotsMixin" -> FlightHooks.slots(node, "Shelf", 3);
            case "CampfireSlotsMixin" -> FlightHooks.slots(node, "Campfire", 4);
            case "VoxelIngestMixin" -> LoopGuards.voxy(node);
            case "ChunkTrackerMixin" -> LoopGuards.readiness(node);
            default -> true;
        };
        if (applied) LOG.info("Applied performance patch {} to {}", name, target);
        else LOG.warn("Unexpected layout in {}. Skipped performance patch {}", target, name);
    }
}
