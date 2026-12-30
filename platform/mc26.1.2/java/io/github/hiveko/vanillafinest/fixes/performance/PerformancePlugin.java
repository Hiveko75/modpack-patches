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
 * 26.1.2 client config only: those performance patches of the newer game versions whose hooked code is the same
 * here, bound to the 26.1.2 pack's own mod versions and class files. Delegate the existing Modpack Patches modules
 * unchanged. Not in this version: the two Sodium drain fixes and the Iris batch guard (Sodium 0.9.1 has no buffer
 * arena), the camera section grid and the Better Block Entities slot scans (their classes do not exist here), and the pipeline preloads.
 */
public final class PerformancePlugin extends MixinPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";
    private final Set<String> selected = new LinkedHashSet<>();
    private static final String SODIUM = "0.9.1+mc26.1.2";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    // This tick class has the same code as in the alphas of the newer game version the filter was verified with.
    private static boolean verifiedSmokeTick() {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("asyncparticles");
        if (mod.isEmpty()) return false;
        String version = mod.get().getMetadata().getVersion().getFriendlyString();
        if (!"26.1.5.1-alpha.1".equals(version)) {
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
        if (game == null || !"26.1.2".equals(game.getMetadata().getVersion().getFriendlyString())) return;
        if (!Boolean.parseBoolean(FixesSettings.get("performance.enabled", "true").trim())) return;

        PerformanceOptions plan = PerformanceOptions.ACTIVE;
        boolean sodium = supportsSodium();
        boolean smoke = supportsSmoke();
        boolean touch = supportsTouch();
        // ScalableLux replaces the light engine: it leaves a chunk's sky light sources empty and skips the scan
        // this change shortens. Beside it the two hooks would only sit on the same methods and do nothing.
        boolean lux = loader.isModLoaded("scalablelux");
        if (lux && flag("skylight", true)) LOG.info("Sky light change left out: ScalableLux replaces that scan");
        boolean skylight = supportsSkylight(lux);
        boolean readiness = supportsReadiness();

        // A switch of its own under the Sodium one, so this change can be compared alone: off, everything else stays.
        add(sodium && flag("nativeBuffer", true), "NativeBufferMixin");
        add(touch, "LivingStateMixin", "DrawnEntitiesMixin");
        add(skylight, "PacketLightMixin", "SkyLightMixin");
        add(readiness, "ChunkTrackerMixin");
        add(smoke, "CampfireSmokeLightMixin");
        add(plan.preload(), "ResourcePreloadMixin");
        LOG.info("26.1.2 performance mixins selected {}", selected);
        LOG.info("26.1.2 preload and camera options {}", plan);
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
                && matches("lambdynlights", "4.11.3+26.1.2",
                    "dev/lambdaurora/lambdynlights/LambDynLights.class",
                    "92BE4060BFCFACC2E221AC1378BA9BD568E4C704D1CE6E328E43196A42A1AD6A",
                    "dev/lambdaurora/lambdynlights/engine/source/ParticleLightSourceBehavior.class",
                    "5F809BFBAC59E36DBDF22DC3A9F91F425553756B47AC895C9BB1CA167D25D387",
                    "dev/lambdaurora/lambdynlights/mixin/ParticleGroupMixin.class",
                    "5F460FA4C4BE07B9857B79DA7F7C1092379DD8EE3DDD6DA14F6E6A299A138CDA",
                    "dev/lambdaurora/lambdynlights/mixin/lightsource/ParticleMixin.class",
                    "EF7C7D8EC806F9E16D422DC9B1828F343C2AD07F79C488F5EF9FACC477B24DD2")
                && matches("minecraft", "26.1.2",
                    "net/minecraft/client/particle/Particle.class",
                    "3A901771FBBB53FF97214E473C1DEDCD2AB05341508E07EB590FABE17ED68517",
                    "net/minecraft/client/particle/CampfireSmokeParticle.class",
                    "67CE9A5E255631D9736E83EB5D79EA95389DDE1983CFAAA440F37E647893AC3E",
                    "net/minecraft/client/particle/ParticleGroup.class",
                    "322173F49FC3276020B9CDD6D6FA2F82C7A030E543E7DBCF05D705D843CB0851")
                && verifiedSmokeTick();
    }

    private static boolean supportsTouch() {
        return flag("touch", true)
                && matches("touch_n_motion", "1.0.5",
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "363A816E39A3B00DDBD74D70165C587B443E04A4A91715F87A1DA92D478E5867",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "228C0B1AEDC4C61A7E216AA63323298EEF999A47DD0E727AEAE58D5E2F64F247")
                && matches("minecraft", "26.1.2",
                    "net/minecraft/client/renderer/entity/state/LivingEntityRenderState.class",
                    "4FFDDE1A9B918A0A7FCB3F4951A82789CBF1AB1AEF297D9D49917A80DE7FFD96");
    }

    private static boolean supportsSkylight(boolean lux) {
        return !lux && flag("skylight", true)
                && matches("minecraft", "26.1.2",
                    "net/minecraft/world/level/lighting/ChunkSkyLightSources.class",
                    "864A79485E08CF347286F81CF12A05FDF9F64A579AFE140E7CD854CFECC37229",
                    "net/minecraft/world/level/chunk/LevelChunk.class",
                    "E7B3DA1EE516413D2C8BD3C9E2F04A201D434E05335C858EB5D7DC1EB50F7683",
                    "net/minecraft/world/level/chunk/ChunkAccess.class",
                    "B46DF479A48FF20ACCC20F55344E8BCEE8F3CE4C37DF53A63537912D38D76DEC");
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
            case "ChunkTrackerMixin" -> LoopGuards.readiness(node);
            default -> true;
        };
        if (applied) LOG.info("Applied performance patch {} to {}", name, target);
        else LOG.warn("Unexpected layout in {}. Skipped performance patch {}", target, name);
    }
}
