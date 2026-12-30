package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;

/** Only 26.3 and 26.4.1 have the verified Sodium arena and Iris layouts. */
abstract class ArenaSelection extends SlotSelection {
    private static final String ARENA = "net/caffeinemc/mods/sodium/client/gpu/arena/";

    @Override final Arena arena(boolean sodium) {
        boolean notify = flag("sodiumDrainNotify", true);
        boolean budget = flag("sodiumDrainBudget", true);
        boolean iris = flag("irisBatchGuard", true);
        boolean verified = supportsDrainHooks(sodium, notify, budget, iris);
        boolean layout = supportsBatchLayout(iris, verified);
        boolean irisBatches = supportsIrisBatches(iris, layout);
        return new Arena(verified && notify, verified && budget, irisBatches);
    }

    @Override protected boolean applyLayout(String name, ClassNode node) {
        return "IrisGeometryMixin".equals(name) ? IrisHooks.install(node) : super.applyLayout(name, node);
    }

    @Override boolean replacesSkyScan(FabricLoader loader) { return false; }

    boolean motionOwned() { return false; }

    @Override final boolean supportsTouch() {
        return flag("touch", true)
                && !motionOwned()
                && matches("touch_n_motion", PerformancePins.TOUCH,
                    "strm/touchnmotion/interaction/DrawnEntities.class",
                    "363A816E39A3B00DDBD74D70165C587B443E04A4A91715F87A1DA92D478E5867",
                    "strm/touchnmotion/mixin/modern/StateEntityMixin.class",
                    "FC4BA369D9EE815B957E9107F86F61C8D350711BE53CCC9A6EFF07208D3D5E79");
    }

    private static boolean supportsDrainHooks(boolean sodium, boolean notify, boolean budget, boolean iris) {
        return sodium && (notify || budget || iris) && matches("sodium", PerformancePins.SODIUM.version(),
                    ARENA + "SharedBufferArena.class",
                    PerformancePins.ARENA.sharedArena(),
                    ARENA + "RegionAllocatorHandle.class",
                    "F81D47A9E5DFBADCC59171FD2018A4CEE06FEFED76B3086723CEC4376A2E386E",
                    ARENA + "BufferArena.class",
                    PerformancePins.ARENA.bufferArena(),
                    ARENA + "DefragmentingBufferArena.class",
                    "DA00254F0BAA3C756600A0D21B42688B74746A35CBD37BCA8E15BAB7F4533ABE",
                    ARENA + "ArenaAggregator.class",
                    PerformancePins.ARENA.aggregator(),
                    ARENA + "ArenaAggregator$DefragBudget.class",
                    "532AB2C67A90D9E626F20018AE601E5676D45D4ABDD6833A57668608FEEE0CBC");
    }

    private static boolean supportsBatchLayout(boolean iris, boolean verified) {
        return verified && iris && matches("sodium", PerformancePins.SODIUM.version(),
                    ARENA + "ArenaAggregator$DataType.class", "9C84E56F6C9F85EBDCF292B6E9D73E3C2C58E4CDD9E5C8330A450CF547FF51D3",
                    ARENA + "BufferSegment.class", "07C0348BF9CFCE04958C34BBEE3BED9888B6FC581C64DAA0D5BB2FA2201076AA",
                    ARENA + "AllocatorBase.class", "97C6C3B1C99BE5CC309CEB3E738373166F727AEFB406B07D1EF9A98EFAB59973");
    }

    private static boolean supportsIrisBatches(boolean iris, boolean layout) {
        return iris && layout
                && matches("iris", PerformancePins.IRIS.version(),
                    "net/irisshaders/iris/compat/sodium/mixin/MixinRenderRegion.class", PerformancePins.IRIS.mixinRenderRegion(),
                    "net/irisshaders/iris/mixinterface/ShadowRenderRegion.class", "6F3C9B03B8BF431AF8687DDF1A1D09B2B66EDBCB7DC4BF24F755F800073C5F4C")
                && matches("sodium", PerformancePins.SODIUM.version(),
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion.class", PerformancePins.ARENA.renderRegion(),
                    "net/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion$1.class", "76AD3374574BD6F8148C07D0D43B5B4A5B006A2E7FA064BF4544D641DAEB9F1C",
                    "net/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage.class", "41649493F9868E172C97916C3D12A5CEBCF254507816BC6688899EFCA15582AA",
                    "net/caffeinemc/mods/sodium/client/gpu/device/batch/MultiDrawBatch.class", "AE460CC7B5D6D9BE12990740FA6036B524911E8558C79A9102E76D3D8B65C1F4",
                    "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class", "0F16663D97DB3EB5D6F99F0A9F358C01792EAC16479F3CA8167D9942D5CAF6DD");
    }
}
