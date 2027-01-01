package io.github.hiveko.vanillafinest.fixes.performance;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 26.2 warm-up: the flight classes at the first resource load, and two pilots that are off by default, Sodium's
 * terrain pipelines and the FXAA post chain. Pipeline objects stay with the game and their owning mods.
 *
 * <p>In 26.2 a draw compiles a pipeline through the device's own cache ({@code getOrCompilePipeline}), and
 * {@code GpuDevice.precompilePipeline} fills that same cache on Vulkan and on OpenGL. The cache is keyed by the
 * pipeline object, so a warm-up only helps when it hands over the very object a pass will bind.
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
        // The names of the newer versions' list that exist in this version.
        if (initial) resolveFlightClasses(plan);
        if (!plan.terrain() && !plan.fxaaPreload()) return;
        boolean vulkan;
        try {
            String backend = RenderSystem.getDevice().getDeviceInfo().backendName();
            vulkan = "Vulkan".equalsIgnoreCase(backend);
            if (!(vulkan || "OpenGL".equalsIgnoreCase(backend))
                    || mc.options.improvedTransparency().get()
                    || mc.gameRenderer.gameRenderState().useShaderTransparency() || shaders()) {
                LOG.info("Skipping pipeline warm-up for {} or current shader/transparency settings", backend);
                return;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("Cannot verify current render mode. Skipping warm-up", e);
            return;
        }
        warmPipelines(mc, plan, vulkan);
    }

    private static void resolveFlightClasses(PerformanceOptions plan) {
        if (plan.flightClasses()) resolve("Flight", List.of(
                "net.minecraft.client.particle.FireworkParticles",
                "io.github.hiveko.vanillafinest.fixes.elytratrails.UnfoldingWings",
                "dbrighthd.elytratrails.rendering.WingTipSampler$EmfInfo",
                "dbrighthd.elytratrails.rendering.Trail$Point",
                "com.google.common.base.CaseFormat$1",
                "net.minecraft.util.HashOps$MapHashBuilder",
                "net.minecraft.core.component.DataComponentPatch$SplitResult",
                "com.google.common.primitives.Shorts"));
    }

    private static void warmPipelines(Minecraft mc, PerformanceOptions plan, boolean vulkan) {
        if (plan.fxaaPreload() && mc.level == null) {
            try {
                FxaaWarmup.run(mc);
            } catch (ReflectiveOperationException | java.io.IOException | LinkageError | RuntimeException e) {
                LOG.warn("Skipping FXAA preload", e);
            }
        }
        if (plan.terrain()) {
            try {
                // CBBG for 26.2 (1.5.0 and 1.5.1) swaps the pipeline when a pass binds it, on Vulkan only (its
                // RenderPassMixin leaves OpenGL alone). With an unread CBBG on Vulkan the bound object is unknown:
                // nothing is warmed.
                boolean cbbg = FabricLoader.getInstance().isModLoaded("cbbg");
                if (vulkan && cbbg && !plan.floatPass()) {
                    LOG.info("Skipping terrain warm-up: this CBBG file was not read");
                } else {
                    SodiumWarmup.run(vulkan && cbbg ? mainAttachment(mc) : null);
                }
            } catch (LinkageError | RuntimeException e) {
                LOG.warn("Skipping terrain warm-up", e);
            }
        }
    }

    private static boolean shaders() throws ReflectiveOperationException {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return false;
        Object pack = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack").invoke(null);
        return !(pack instanceof Optional<?> current) || current.isPresent();
    }

    /**
     * What Sodium's terrain pass gives CBBG when it binds a pipeline: the main target's one colour attachment
     * ({@code TerrainRenderPass.getTarget} is the main target while Improved Transparency is off).
     */
    private static List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> mainAttachment(Minecraft mc) {
        var view = mc.gameRenderer.mainRenderTarget().getColorTextureView();
        if (view == null) throw new IllegalStateException("No main colour target at load");
        return List.of(new RenderPassDescriptor.Attachment<>(view, Optional.empty()));
    }

    static void warm(String name, RenderPipeline pipeline,
                     List<RenderPassDescriptor.Attachment<Optional<org.joml.Vector4fc>>> attachments) {
        long start = System.nanoTime();
        RenderPipeline bound = pipeline;
        GpuFormat format = null;
        if (attachments != null) {
            try {
                // What CBBG's RenderPassMixin calls at the head of setPipeline: it answers its float variant of the
                // pipeline for these attachments (made once and kept), or the given one when there is nothing to swap.
                format = attachments.getFirst().textureView().texture().getFormat();
                Object swapped = Class.forName("com.qb20nh.cbbg.render.d")
                        .getMethod("a", RenderPipeline.class, List.class).invoke(null, pipeline, attachments);
                if (!(swapped instanceof RenderPipeline variant)) {
                    LOG.warn("Skipping {} {}: unexpected answer from CBBG", name, pipeline.getLocation());
                    return;
                }
                bound = variant;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOG.warn("Skipping " + name + " " + pipeline.getLocation() + ": CBBG's variant is unavailable", e);
                return;
            }
        }
        // Only the object a pass will bind is compiled: with a float variant, the 8-bit one is left alone.
        CompiledRenderPipeline compiled = RenderSystem.getDevice().precompilePipeline(bound);
        LOG.info("Warm {} id={} key={} bound={} boundKey={} target={} valid={} us={}", name, pipeline.getLocation(),
                System.identityHashCode(pipeline), bound.getLocation(), System.identityHashCode(bound), format,
                compiled != null && compiled.isValid(), (System.nanoTime() - start) / 1000);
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
