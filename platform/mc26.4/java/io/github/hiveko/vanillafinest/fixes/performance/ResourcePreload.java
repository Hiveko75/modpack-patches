package io.github.hiveko.vanillafinest.fixes.performance;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;
import io.github.hiveko.vanillafinest.fixes.PatchOwners;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.resources.Identifier;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout.Subpass;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Opt-in 26.4.1 warm-up. Pipeline objects stay with the game and their owning mods. */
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
        if (!plan.terrain() && !plan.skyFade() && !plan.airHaze() && !plan.fxaaPreload()) return;
        try {
            String backend = RenderSystem.getDevice().getDeviceInfo().backendName();
            if (!("Vulkan".equalsIgnoreCase(backend) || "OpenGL".equalsIgnoreCase(backend))
                    || mc.gameRenderer.useImprovedTransparency() || shaders()) {
                LOG.info("Skipping pipeline warm-up for {} or current shader/transparency settings", backend);
                return;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("Cannot verify current render mode. Skipping warm-up", e);
            return;
        }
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
        FloatPass floats = plan.floatPass() ? floatPass(mc) : null;
        // The haze renderer binds the unmodified pipeline even when AP accelerates particles.
        if (plan.airHaze() && mc.level == null) {
            try {
                airHaze(mc, floats);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOG.warn("Air haze preload skipped", e);
            }
        }
        if (plan.terrain() || plan.skyFade()) {
            try {
                SodiumWarmup.run(mc, floats, plan);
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

    @FunctionalInterface
    interface FloatPass {
        boolean warm(RenderPipeline pipeline, Subpass base) throws ReflectiveOperationException;
    }

    private static FloatPass floatPass(Minecraft mc) {
        try {
            if (PatchOwners.floatApi()) {
                Method warm = Class.forName("com.qb20nh.cbbg.compat.PipelineWarmUp")
                        .getMethod("warm", RenderPipeline.class, Subpass.class);
                return (pipeline, base) -> Boolean.TRUE.equals(warm.invoke(null, pipeline, base));
            }
            // CBBG 1.5.1 or the fingerprint-checked legacy fork.
            if (Boolean.TRUE.equals(Class.forName("com.qb20nh.cbbg.CbbgClient")
                    .getMethod("isEnabled").invoke(null))) {
                // While 1.5.1 is on, RGBA16F is the only format it offers. If its settings file was edited to rgba8,
                // these copies are just not used. The live target cannot be asked: after a reload in a world it can
                // still be the 8-bit FXAA picture.
                if (ModuleCheck.matches("cbbg.float")) {
                    return (pipeline, base) -> {
                        Subpass pass = FloatLayouts.of(base);
                        return pass != null && RenderSystem.getCompiledPipelineNullable(pipeline, pass) != null;
                    };
                }
                // The menu framebuffer may still be 8-bit. Ask the same effective-mode
                // resolver as CBBG's FloatPipelineWarmUp before falling back to the live target.
                var cfg = Class.forName("com.qb20nh.cbbg.b.a");
                var mode = Class.forName("com.qb20nh.cbbg.b.a$d");
                var resolve = Class.forName("com.qb20nh.cbbg.render.h").getDeclaredMethod("a", mode);
                var configured = cfg.getMethod("c").invoke(cfg.getMethod("a").invoke(null));
                GpuFormat format = resolve.trySetAccessible() && resolve.invoke(null, configured) == mode.getField("b").get(null)
                        ? GpuFormat.RGBA16_FLOAT : mc.gameRenderer.mainRenderTarget().getColorTextureView().texture().getFormat();
                if (format == GpuFormat.RGBA16_FLOAT || format == GpuFormat.RGBA32_FLOAT) {
                    Method convert = Class.forName("com.qb20nh.cbbg.render.g")
                            .getMethod("a", Subpass.class, GpuFormat.class);
                    return (pipeline, base) -> {
                        Subpass pass = (Subpass) convert.invoke(null, base, format);
                        return pass != null && RenderSystem.getCompiledPipelineNullable(pipeline, pass) != null;
                    };
                }
                LOG.info("No CBBG float target at load. Main format {}", format);
            } else LOG.info("CBBG disabled");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOG.warn("CBBG pass unavailable", e);
        }
        return null;
    }

    /**
     * Optional bridge for Presentation Tweaks, which calls it by this name when CBBG has no warm-up call of its own:
     * CBBG 1.5.1 and the old, verified fork.
     */
    public static boolean warmLegacyFloat(RenderPipeline pipeline, Subpass base) throws ReflectiveOperationException {
        if (!RenderSystem.isOnRenderThread() || PatchOwners.floatApi() || !PerformanceOptions.ACTIVE.floatPass())
            return false;
        FloatPass old = floatPass(Minecraft.getInstance());
        return old != null && old.warm(pipeline, base);
    }

    private static boolean mistShader(Minecraft mc) {
        return mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath(
                "atmospherics", "shaders/core/particle_no_cutoff.fsh")).isPresent();
    }

    private static void airHaze(Minecraft mc, FloatPass floats) throws ReflectiveOperationException {
        var client = Class.forName("com.beash.atmospherics.AtmosphericsClient");
        var config = client.getMethod("getConfig").invoke(null);
        if (config == null || !config.getClass().getField("airHazeEnabled").getBoolean(config)
                || !Boolean.FALSE.equals(client.getMethod("isShaderPackActive").invoke(null))
                || !mistShader(mc)) {
            LOG.info("Skipping air haze for current settings or missing shader");
            return;
        }
        // AirHazeRenderer.draw uses this exact instance with COLOR_DEPTH. Do not call draw,
        // construct particles or feed this lookup through GpuParticlePipelines.of.
        var field = Class.forName("com.beash.atmospherics.particle.AmbientMistParticle")
                .getDeclaredField("ADDITIVE_PIPELINE");
        if (field.trySetAccessible() && field.get(null) instanceof RenderPipeline pipeline)
            warm("air haze", pipeline, floats);
        else LOG.warn("Atmospherics air haze pipeline unavailable");
    }

    static void warm(String name, RenderPipeline pipeline, FloatPass floats) {
        long start = System.nanoTime();
        Subpass base = RenderPassLayouts.COLOR_DEPTH.subpass(0);
        boolean ready = RenderSystem.getCompiledPipelineNullable(pipeline, base) != null;
        boolean variant = false;
        if (ready && floats != null) {
            try {
                variant = floats.warm(pipeline, base);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOG.warn("Additional float pass unavailable for " + name, e);
            }
        }
        LOG.info("Warm {} id={} key={} base={} float={} us={}", name, pipeline.getLocation(),
                System.identityHashCode(pipeline), ready, variant, (System.nanoTime() - start) / 1000);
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
