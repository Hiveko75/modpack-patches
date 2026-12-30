package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceOptions.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceOptions.flag;
import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.MixinPlugin;
import io.github.hiveko.vanillafinest.fixes.PatchOwners;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.injection.InjectionPoint;
import org.spongepowered.asm.mixin.injection.points.BeforeInvoke;
import org.spongepowered.asm.mixin.injection.struct.InjectionPointData;
import org.spongepowered.asm.mixin.refmap.IMixinContext;

/** 26.4 client config only. Delegate the existing Modpack Patches modules unchanged. */
public final class PerformancePlugin extends MixinPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";
    private final Set<String> selected = new LinkedHashSet<>();
    private static final String BBE = "betterblockentities/client/render/immediate/blockentity/manager/SpecialBlockEntityManager$";
    private static final String SODIUM = "0.9.4+mc26.4";
    private static final String ARENA = "net/caffeinemc/mods/sodium/client/gpu/arena/";
    private static final String CHUNK = "net/caffeinemc/mods/sodium/client/render/chunk/";

    // Only the campfire light filter shares the verified tick path across these alphas.
    private static boolean verifiedSmokeTick() {
        var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("asyncparticles");
        if (mod.isEmpty()) return false;
        String version = mod.get().getMetadata().getVersion().getFriendlyString();
        if (!"26.4.5.1-alpha.1".equals(version) && !"26.4.5.1-alpha.2".equals(version)) {
            LOG.warn("Skipping campfire light filter for unverified AsyncParticles {}", version);
            return false;
        }
        return matches("asyncparticles", version,
                    "fun/qu_an/minecraft/asyncparticles/client/core/particle/tick/TickParticleRecursiveAction.class",
                    "45E85276F1CF7B08ACC0793A6A7BE964F6AD512767EC487E8BF791B7AC95196D");
    }

    // Optional match counts cannot protect against a failure while Mixin parses the point.
    private static boolean supportsLightCopyPoint() {
        try {
            var data = InjectionPointData.class;
            if (data.isInterface() || !IMixinContext.class.isInterface()) {
                throw new ReflectiveOperationException("Unexpected Mixin context or injection data type");
            }
            BeforeInvoke.class.getConstructor(data);
            checkLightMethod(BeforeInvoke.class, "find", boolean.class, String.class, InsnList.class, Collection.class);
            checkLightMethod(data, "get", boolean.class, String.class, boolean.class);
            checkLightMethod(data, "getMixin", IMixinContext.class);
            checkLightMethod(IMixinContext.class, "getTargetClassRef", String.class);

            // Resolve the same name as @At without initializing the point during plugin setup.
            Class.forName(LightCopyInvoke.ID, false, PerformancePlugin.class.getClassLoader())
                    .asSubclass(InjectionPoint.class).getConstructor(data);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LOG.warn("Skipping light pages. Incompatible Mixin injection point ({}). Using vanilla copies.",
                    failure.toString());
            return false;
        }
    }

    private static void checkLightMethod(Class<?> owner, String name, Class<?> result, Class<?>... parameters)
            throws NoSuchMethodException {
        var method = owner.getMethod(name, parameters);
        int flags = method.getModifiers();
        if (!Modifier.isPublic(owner.getModifiers()) || method.getReturnType() != result || Modifier.isStatic(flags)
                || (!owner.isInterface() && Modifier.isAbstract(flags))) {
            throw new NoSuchMethodException(owner.getName() + "." + name);
        }
    }

    @Override public void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("vf_frame_trials")) {
            LOG.info("Performance patches disabled while Frame Trials is installed.");
            return;
        }
        var game = loader.getModContainer("minecraft").orElse(null);
        if (game == null || !"26.4.1".equals(game.getMetadata().getVersion().getFriendlyString())) return;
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

        // Old Extra jars redirect the same clone. Newer diagnostics-only hooks can coexist.
        boolean lightPages = supportsLightPages(loader);

        add(lightPages && supportsLightCopyPoint(), "LightMapMixin", "LightCloneMixin", "LightCopyMixin");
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
        LOG.info("26.4.1 performance mixins selected {}", selected);
        LOG.info("26.4.1 preload and camera options {}", plan);
    }

    private static boolean supportsSlots() {
        return flag("bbeSlots", true) && matches("betterblockentities", "1.5.1+mc26.4",
                BBE + "ShelfManager.class", "317FB28E43647471DD32D054E1699692F089159F925A76AB3C3944D03CD2C740",
                BBE + "CampfireManager.class", "A9CBAD38BFEAF2A22A7CB05AA91932F87F98CF134C349D3084FAAC7C1348AD00")
                && matches("minecraft", "26.4.1",
                "net/minecraft/core/NonNullList.class", "610078F666EBE96F08832ECA6D0FE86816898BB5DCF47F1E2C931F28164F6518",
                "net/minecraft/world/level/block/entity/ShelfBlockEntity.class",
                "75DAAE8C3AD3CC90E519542797B45C37975DD8A9DCDD2D6F57F2C5E4F9945CBF",
                "net/minecraft/world/level/block/entity/CampfireBlockEntity.class",
                "A4D6B23D9872129A5A5D2F5639415EB018363FE82DE666F11F34772A0D075124");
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
                    "5AC877C5F8EC0EC2892F3529A995CA5A46150A178DBDBDE5D46C8345C5FD192F",
                    ARENA + "RegionAllocatorHandle.class",
                    "F81D47A9E5DFBADCC59171FD2018A4CEE06FEFED76B3086723CEC4376A2E386E",
                    ARENA + "BufferArena.class",
                    "6D358C863C5290E59F279AAC213FC0115F3B64AA92DD809C2AF25DBDBD16E013",
                    ARENA + "DefragmentingBufferArena.class",
                    "DA00254F0BAA3C756600A0D21B42688B74746A35CBD37BCA8E15BAB7F4533ABE",
                    ARENA + "ArenaAggregator.class",
                    "9A8CF18017BA7958FF6C685BAEB132CC9F247BC51B72895A39007111355B337B",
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
                && matches("iris", "1.12.5+mc26.4.1",
                    "net/irisshaders/iris/compat/sodium/mixin/MixinRenderRegion.class", "AB7462ED891A0BB407379D10A0CDC374C3E9DCA2A4FAF0242601C51FDBC042C3",
                    "net/irisshaders/iris/mixinterface/ShadowRenderRegion.class", "6F3C9B03B8BF431AF8687DDF1A1D09B2B66EDBCB7DC4BF24F755F800073C5F4C")
                && matches("sodium", SODIUM,
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion.class", "9685D9F741DFE97EA93B23AEDA207F0BFD160D70DA8414D03EBCCB87B0532B02",
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion$1.class", "76AD3374574BD6F8148C07D0D43B5B4A5B006A2E7FA064BF4544D641DAEB9F1C",
                    "net/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage.class", "41649493F9868E172C97916C3D12A5CEBCF254507816BC6688899EFCA15582AA",
                    "net/caffeinemc/mods/sodium/client/gpu/device/batch/MultiDrawBatch.class", "AE460CC7B5D6D9BE12990740FA6036B524911E8558C79A9102E76D3D8B65C1F4",
                    "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class", "0F16663D97DB3EB5D6F99F0A9F358C01792EAC16479F3CA8167D9942D5CAF6DD");
    }

    private static boolean supportsSmoke() {
        return flag("campfireSmokeLightFilter", true)
                && matches("lambdynlights", "4.14.1+26.4",
                    "dev/lambdaurora/lambdynlights/LambDynLights.class",
                    "DABCD2F43291F56E656325C92776DFE45B53A029985DD905505953B663AE34CA",
                    "dev/lambdaurora/lambdynlights/engine/source/ParticleLightSourceBehavior.class",
                    "5F809BFBAC59E36DBDF22DC3A9F91F425553756B47AC895C9BB1CA167D25D387",
                    "dev/lambdaurora/lambdynlights/mixin/ParticleGroupMixin.class",
                    "5F460FA4C4BE07B9857B79DA7F7C1092379DD8EE3DDD6DA14F6E6A299A138CDA",
                    "dev/lambdaurora/lambdynlights/mixin/lightsource/ParticleMixin.class",
                    "EF7C7D8EC806F9E16D422DC9B1828F343C2AD07F79C488F5EF9FACC477B24DD2")
                && matches("minecraft", "26.4.1",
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
                && !PatchOwners.motion()
                && matches("touch_n_motion", "1.0.5+26.4",
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "363A816E39A3B00DDBD74D70165C587B443E04A4A91715F87A1DA92D478E5867",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "FC4BA369D9EE815B957E9107F86F61C8D350711BE53CCC9A6EFF07208D3D5E79");
    }

    private static boolean supportsSkylight() {
        return flag("skylight", true)
                && matches("minecraft", "26.4.1",
                    "net/minecraft/world/level/lighting/ChunkSkyLightSources.class",
                    "864A79485E08CF347286F81CF12A05FDF9F64A579AFE140E7CD854CFECC37229",
                    "net/minecraft/world/level/chunk/LevelChunk.class",
                    "026DB1FFCD2AE2B0367E656BA404B664929D222F1126C2647AB32E1FC7B2F0DA",
                    "net/minecraft/world/level/chunk/ChunkAccess.class",
                    "626BF78A7E436DCA2506F1BFBB67F41855679A6F119121B4847D521C5043EE5D");
    }

    private static boolean supportsReadiness() {
        return flag("readiness", true)
                && matches("sodium", SODIUM,
                    CHUNK + "map/ChunkTracker.class",
                    "4D213A5D14FC44A07F5AACCA9CF8E71E50ADB2BA96C788DCB0D3C0F6E728B3C4",
                    CHUNK + "map/ChunkStatus.class",
                    "263596654D95FD8692FD94DFDD547A32EF953C657B63E8D5B2AD3C62342B5ABD");
    }

    private static boolean supportsLightPages(FabricLoader loader) {
        return PerformanceOptions.LIGHT_PAGES_ENABLED
                && loader.getModContainer("vf_frame_trials_extra")
                    .map(mod -> mod.findPath("io/github/hiveko/frametrials/mixin/LightCloneMixin.class").isEmpty())
                    .orElse(true)
                && matches("minecraft", "26.4.1",
                "net/minecraft/world/level/lighting/BlockLightSectionStorage$BlockDataLayerStorageMap.class",
                "D7199CF409D1071B3146E060838B5AAA7C2DE77FCF07169F61117B79DC7CA435",
                "net/minecraft/world/level/lighting/DataLayerStorageMap.class",
                "ED9F00378ED284141823079BC844840432D5A34E86CB121DD7583D28C0B2CF97",
                "net/minecraft/world/level/lighting/LayerLightSectionStorage.class",
                "3F06CFD12E680B25522DB599203703218A6FA32D5546DD4A54E3A6EBFAF491ED",
                "net/minecraft/world/level/lighting/SkyLightSectionStorage$SkyDataLayerStorageMap.class",
                "8F208949F8F14B6BF9D0B9C253B4539704D9E06BDCA9DE79296033D0292B43BD",
                "net/minecraft/world/level/lighting/BlockLightSectionStorage.class",
                "A732289C111D6E5913E7C8C1D44C176B52B22697433E5E667404BB01D6524505",
                "net/minecraft/world/level/lighting/SkyLightSectionStorage.class",
                "65673A1E5696E44DFA9606E6243653B244C076A5A156AEE0794401DD7F4B3090");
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
            case "ChunkTrackerMixin" -> LoopGuards.readiness(node);
            default -> true;
        };
        if (applied) LOG.info("Applied performance patch {} to {}", name, target);
        else LOG.warn("Unexpected layout in {}. Skipped performance patch {}", target, name);
    }
}
