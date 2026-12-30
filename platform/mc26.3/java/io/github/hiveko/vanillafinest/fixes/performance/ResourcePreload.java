package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.hiveko.vanillafinest.fixes.PreloadPolicy;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 26.3 warm-up. Pipeline objects stay with the game and their owning mods.
 *
 * <p>26.3 compiles one program per pipeline (no render pass layouts), and CBBG adds its float variant when a pass
 * binds the pipeline. So a warm-up here is the game's own lookup, then CBBG's own lookup for the main target.
 */
public final class ResourcePreload {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private static final long BUDGET = 80_000_000L;
    private static boolean firstLoad = true;
    private ResourcePreload() {}

    public static void afterLoad(Minecraft mc) {
        if (!RenderSystem.isOnRenderThread()) return;
        var plan = PerformanceOptions.ACTIVE;
        boolean initial = firstLoad;
        firstLoad = false;
        if (initial) resolveFlightClasses(plan);
        // Only scan during menu loads. Never do the bulk work on an in-world refresh.
        boolean bulk = plan.cbbgAll() && mc.level == null;
        if (!plan.terrain() && !plan.fxaaPreload() && !bulk) return;
        String backend;
        try {
            backend = RenderSystem.getDevice().getDeviceInfo().backendName();
            if (!("Vulkan".equalsIgnoreCase(backend) || "OpenGL".equalsIgnoreCase(backend))
                    || mc.gameRenderer.useImprovedTransparency() || shaders()) {
                LOG.info("Skipping pipeline warm-up for {} or current shader/transparency settings", backend);
                return;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("Cannot verify current render mode. Skipping warm-up", e);
            return;
        }
        if (bulk) preloadAll(mc, backend);
        warmPipelines(mc, plan);
    }

    private static void resolveFlightClasses(PerformanceOptions plan) {
        if (plan.flightClasses()) resolve("Flight", List.of(
                "net.minecraft.client.particle.FireworkParticles",
                "io.github.hiveko.vanillafinest.fixes.elytratrails.UnfoldingWings",
                "dbrighthd.elytratrails.rendering.WingTipSampler$EmfInfo",
                "dbrighthd.elytratrails.rendering.Trail$Point",
                "net.minecraft.client.resources.metadata.texture.PaletteMetadataSection",
                "com.google.common.base.CaseFormat$1",
                "net.minecraft.util.HashOps$MapHashBuilder",
                "net.minecraft.core.component.DataComponentPatch$SplitResult",
                "com.google.common.primitives.Shorts"));
    }

    private static void warmPipelines(Minecraft mc, PerformanceOptions plan) {
        if (plan.fxaaPreload() && mc.level == null) {
            try {
                FxaaWarmup.run(mc);
            } catch (ReflectiveOperationException | java.io.IOException | LinkageError | RuntimeException e) {
                LOG.warn("Skipping FXAA preload", e);
            }
        }
        if (plan.terrain()) {
            try {
                SodiumWarmup.run(mc, plan.floatPass() ? floatTarget(mc) : null);
            } catch (LinkageError | RuntimeException e) {
                LOG.warn("Skipping terrain warm-up", e);
            }
        }
    }

    private static void preloadAll(Minecraft mc, String backend) {
        long start = System.nanoTime();
        try {
            if (!"OpenGL".equalsIgnoreCase(backend)) {
                LOG.info("Skipping CBBG preload. Requires OpenGL, current backend is {}", backend);
                return;
            }
            if (mc.options.improvedTransparency().get()) {
                LOG.info("Skipping CBBG preload. Improved Transparency is enabled");
                return;
            }
            if ("false".equalsIgnoreCase(System.getProperty("cbbg.floatPipelineWarmUp"))) {
                LOG.info("Skipping CBBG preload. cbbg.floatPipelineWarmUp=false");
                return;
            }
            // floatTarget checks CBBG's effective mode and the live attachment format.
            var floats = floatTarget(mc);
            if (floats == null) {
                LOG.info("Skipping CBBG preload. No active float target");
                return;
            }

            // Read only the active cache, never the fallback. Both field owners are
            // fingerprinted. No new mixins or per-frame callbacks are needed.
            var lookup = Class.forName("com.qb20nh.cbbg.render.e")
                    .getMethod("a", CompiledRenderPipeline.class, List.class);
            var current = RenderSystem.class.getDeclaredField("currentPipelineCache");
            var entries = PipelineCache.class.getDeclaredField("cache");
            if (!current.trySetAccessible() || !entries.trySetAccessible()
                    || !(current.get(null) instanceof PipelineCache cache)
                    || !(entries.get(cache) instanceof Map<?, ?> live)) {
                LOG.warn("Skipping CBBG preload. Active pipeline cache unavailable");
                return;
            }

            warmCachedPipelines(cache, live, lookup, floats, start);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("CBBG preload stopped. Normal draw path still active", e);
        }
    }

    private static void warmCachedPipelines(PipelineCache cache, Map<?, ?> live, java.lang.reflect.Method lookup, List<?> floats, long start) throws IllegalAccessException {
        // CBBG adds entries to this same map during lookup. Snapshot keys by
        // identity, since two different pipelines may have the same location.
        Object[] keys = live.keySet().toArray();
        int eligible = 0, ready = 0, failed = 0;
        for (Object key : keys) {
            if (!(key instanceof RenderPipeline pipeline)
                    || !(live.get(key) instanceof CompiledRenderPipeline base)) continue;
            try {
                var targets = pipeline.getColorTargetStates();
                if (targets.size() != 1 || targets.getFirst() == null
                        || targets.getFirst().format() != GpuFormat.RGBA8_UNORM) continue;
                eligible++;
                Object variant = lookup.invoke(null, base, floats);
                if (variant instanceof CompiledRenderPipeline && variant != base
                        && live.containsValue(variant)) ready++;
            } catch (InvocationTargetException | LinkageError | RuntimeException e) {
                if (e.getCause() instanceof VirtualMachineError fatal) throw fatal;
                if (++failed <= 3) LOG.warn("CBBG preload skipped " + pipeline.getLocation(), e);
            }
        }
        LOG.info("CBBG preload cache={} snapshot={} eligible={} ready={} added={} errors={} elapsedUs={}",
                System.identityHashCode(cache), keys.length, eligible, ready, live.size() - keys.length,
                failed, (System.nanoTime() - start) / 1000);
    }

    private static boolean shaders() throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return false;
        Object pack = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack").invoke(null);
        return !(pack instanceof Optional<?> current) || current.isPresent();
    }

    /** The main target as CBBG sees it when a pass binds a pipeline: one colour attachment. Null without a float target. */
    private static List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> floatTarget(Minecraft mc) {
        try {
            if (!Boolean.TRUE.equals(Class.forName("com.qb20nh.cbbg.CbbgClient").getMethod("isEnabled").invoke(null))) {
                LOG.info("CBBG disabled");
                return null;
            }
            var view = mc.gameRenderer.mainRenderTarget().getColorTextureView();
            GpuFormat format = view == null ? null : view.texture().getFormat();
            if (format == GpuFormat.RGBA16_FLOAT || format == GpuFormat.RGBA32_FLOAT) {
                return List.of(new RenderPassDescriptor.Attachment<>(view, Optional.empty()));
            }
            LOG.info("No CBBG float target at load. Main format {}", format);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("CBBG pass unavailable", e);
        }
        return null;
    }

    /**
     * Optional 26.3 bridge for fixed 16-bit post passes. CBBG keys the variant on colour formats
     * only. The caller supplies the existing world view, even when FXAA shows its own result.
     * This constructs a descriptor only. Nothing binds, writes or retains the view.
     */
    public static boolean warmPost16(RenderPipeline pipeline, GpuTextureView view) {
        if (!RenderSystem.isOnRenderThread() || pipeline == null || view == null
                || view.texture().getFormat() != GpuFormat.RGBA16_FLOAT
                || "false".equalsIgnoreCase(System.getProperty("cbbg.floatPipelineWarmUp"))
                || !new PreloadPolicy().test("fxaaPreload") || !PerformanceOptions.ACTIVE.floatPass()) return false;
        return warm("bloom", pipeline, List.of(new RenderPassDescriptor.Attachment<>(view, Optional.empty())));
    }

    static boolean warm(String name, RenderPipeline pipeline,
                     List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> floats) {
        long start = System.nanoTime();
        // The lookup a draw makes: the current cache compiles on a miss and keeps the result.
        CompiledRenderPipeline base = RenderSystem.getCompiledPipelineNullable(pipeline);
        boolean variant = false;
        if (base != null && floats != null) {
            try {
                // What CBBG's FrontendRenderPassMixin calls in setPipeline: it builds, compiles and keeps the
                // variant for these attachments, and answers the given pipeline when there is nothing to swap.
                Object swapped = Class.forName("com.qb20nh.cbbg.render.e")
                        .getMethod("a", CompiledRenderPipeline.class, List.class).invoke(null, base, floats);
                variant = swapped instanceof CompiledRenderPipeline && swapped != base;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOG.warn("Additional float pass unavailable for " + name, e);
            }
        }
        LOG.info("Warm {} id={} key={} base={} float={} us={}", name, pipeline.getLocation(),
                System.identityHashCode(pipeline), base != null, variant, (System.nanoTime() - start) / 1000);
        return variant;
    }

    // Same non-initializing lookup as FlightWarmUp. Never preload generated lambda names.
    private static void resolve(String group, List<String> names) {
        long start = System.nanoTime();
        int count = 0;
        for (String name : names) {
            if (System.nanoTime() - start >= BUDGET) break;
            try {
                if (name.contains(".elytratrails.") && !ModuleCheck.matches("elytratrails.model")) continue;
                Class.forName(name, false, ResourcePreload.class.getClassLoader());
                count++;
            } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
                LOG.debug("Skipping {} class {}", group, name, e);
            }
        }
        LOG.info("{} preload resolved {}/{} classes in {} us", group, count, names.size(),
                (System.nanoTime() - start) / 1000);
    }
}
