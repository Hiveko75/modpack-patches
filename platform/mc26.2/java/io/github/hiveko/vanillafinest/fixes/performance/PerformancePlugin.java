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
 * 26.2 client config only: those performance patches of the newer game versions whose hooked code is the same
 * here, bound to the 26.2 pack's own mod versions and class files. Delegate the existing Modpack Patches modules
 * unchanged. Not in this version: the two Sodium drain fixes and the Iris batch guard (Sodium 0.9.1 has no buffer
 * arena). The terrain and FXAA preloads are pilots here, off unless their switch is set (PerformanceOptions).
 */
public final class PerformancePlugin extends MixinPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";
    private final Set<String> selected = new LinkedHashSet<>();
    private static final String BBE = "betterblockentities/client/render/immediate/blockentity/manager/SpecialBlockEntityManager$";
    private static final String SODIUM = "0.9.1+mc26.2";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    // This tick class has the same code as in the alphas of the newer game version the filter was verified with.
    private static boolean verifiedSmokeTick() {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("asyncparticles");
        if (mod.isEmpty()) return false;
        String version = mod.get().getMetadata().getVersion().getFriendlyString();
        if (!"26.2.5.1-alpha.1".equals(version)) {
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
        if (game == null || !"26.2".equals(game.getMetadata().getVersion().getFriendlyString())) return;
        if (!Boolean.parseBoolean(FixesSettings.get("performance.enabled", "true").trim())) return;

        PerformanceOptions plan = PerformanceOptions.ACTIVE;
        boolean slots = supportsSlots();
        boolean sodium = supportsSodium();
        boolean smoke = supportsSmoke();
        boolean touch = supportsTouch();
        // ScalableLux replaces the light engine: it leaves a chunk's sky light sources empty and skips the scan
        // this change shortens. Beside it the two hooks would only sit on the same methods and do nothing.
        boolean lux = loader.isModLoaded("scalablelux");
        if (lux && flag("skylight", true)) LOG.info("Sky light change left out: ScalableLux replaces that scan");
        boolean skylight = supportsSkylight(lux);
        boolean readiness = supportsReadiness();

        add(slots, "ShelfSlotsMixin", "CampfireSlotsMixin");
        // A switch of its own under the Sodium one, so this change can be compared alone: off, everything else stays.
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(touch, "LivingStateMixin", "DrawnEntitiesMixin");
        add(skylight, "PacketLightMixin", "SkyLightMixin");
        add(readiness, "ChunkTrackerMixin");
        add(plan.cameraSections(), "CameraSectionsMixin", "SectionCenterAccessor");
        add(smoke, "CampfireSmokeLightMixin");
        add(plan.preload(), "ResourcePreloadMixin");
        LOG.info("26.2 performance mixins selected {}", selected);
        LOG.info("26.2 preload and camera options {}", plan);
    }

    private static boolean supportsSlots() {
        return flag("bbeSlots", true) && matches("betterblockentities", "1.4.0+mc26.2",
                BBE + "ShelfManager.class", "5749B50AA321DA3AF17881FBE69EDAA74B0E9D2968ED181E0B5A3D9084D27579",
                BBE + "CampfireManager.class", "A306595BDC2887D99EBB33F02B6461058738941EC0A5548174DC64F645E13447")
                && matches("minecraft", "26.2",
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
                    "95FE96D3E351C4EA48225A9EA3096A8AC22D098717DAB7A559D145530FE37ABC",
                    "net/caffeinemc/mods/sodium/client/util/NativeBuffer$BufferReference.class",
                    "2FD3B9180DF380D3E005473A583F9F8B9878F802603675E3F0A267FFBD24EC1A");
    }

    private static boolean supportsSmoke() {
        return flag("campfireSmokeLightFilter", true)
                && matches("lambdynlights", "4.12.5+26.2",
                    "dev/lambdaurora/lambdynlights/LambDynLights.class",
                    "CFCE2A7A3F4CFCCA7E344436C5DB8920A0D6C4E2BA5E6FA54A849CB0AB69513E",
                    "dev/lambdaurora/lambdynlights/engine/source/ParticleLightSourceBehavior.class",
                    "5F809BFBAC59E36DBDF22DC3A9F91F425553756B47AC895C9BB1CA167D25D387",
                    "dev/lambdaurora/lambdynlights/mixin/ParticleGroupMixin.class",
                    "5F460FA4C4BE07B9857B79DA7F7C1092379DD8EE3DDD6DA14F6E6A299A138CDA",
                    "dev/lambdaurora/lambdynlights/mixin/lightsource/ParticleMixin.class",
                    "EF7C7D8EC806F9E16D422DC9B1828F343C2AD07F79C488F5EF9FACC477B24DD2")
                && matches("minecraft", "26.2",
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
                    "228C0B1AEDC4C61A7E216AA63323298EEF999A47DD0E727AEAE58D5E2F64F247")
                && matches("minecraft", "26.2",
                    "net/minecraft/client/renderer/entity/state/LivingEntityRenderState.class",
                    "4FFDDE1A9B918A0A7FCB3F4951A82789CBF1AB1AEF297D9D49917A80DE7FFD96");
    }

    private static boolean supportsSkylight(boolean lux) {
        return !lux && flag("skylight", true)
                && matches("minecraft", "26.2",
                    "net/minecraft/world/level/lighting/ChunkSkyLightSources.class",
                    "864A79485E08CF347286F81CF12A05FDF9F64A579AFE140E7CD854CFECC37229",
                    "net/minecraft/world/level/chunk/LevelChunk.class",
                    "5D5D2D1EEEADED3FF42AC00C6C177E1962156D277D75C2B23F1CDEE0DADF42E4",
                    "net/minecraft/world/level/chunk/ChunkAccess.class",
                    "E105198E160EDABA51F5C2D22B6A1F473DCAAEE10EE2141F772BDDF33BC4B49E");
    }

    private static boolean supportsReadiness() {
        return flag("readiness", true)
                && matches("sodium", SODIUM,
                    CHUNK + "map/ChunkTracker.class",
                    "4D213A5D14FC44A07F5AACCA9CF8E71E50ADB2BA96C788DCB0D3C0F6E728B3C4",
                    CHUNK + "map/ChunkStatus.class",
                    "263596654D95FD8692FD94DFDD547A32EF953C657B63E8D5B2AD3C62342B5ABD");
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
            case "ShelfSlotsMixin" -> FlightHooks.slots(node, "Shelf", 3);
            case "CampfireSlotsMixin" -> FlightHooks.slots(node, "Campfire", 4);
            case "ChunkTrackerMixin" -> LoopGuards.readiness(node);
            default -> true;
        };
        if (applied) LOG.info("Applied performance patch {} to {}", name, target);
        else LOG.warn("Unexpected layout in {}. Skipped performance patch {}", target, name);
    }
}
