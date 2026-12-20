package io.github.hiveko.vanillafinest.fixes.shaders;

import java.lang.reflect.Method;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Polytone GPU particles under an Iris shader pack (26.3, proof of concept).
 *
 * <p>Polytone (26.3-6.9.x) draws its GPU particles in a frame graph pass right after the game's main pass, into the
 * main render target. With a shader pack, Iris builds the picture in its own targets and its final pass, run when
 * the level is finished ({@code WorldRenderingPipeline.finalizeLevelRendering}, just before
 * {@code LevelRenderer.render} pops its matrix), writes the finished picture over the main target. So everything
 * Polytone drew there is gone, and the GPU particles never show.
 *
 * <p>While a shader pack is in use this module keeps Polytone from adding its pass and draws the same particles,
 * with Polytone's own drawing method, after Iris' final pass instead ({@code mixin.polytone.GpuParticlesMixin} and
 * {@code mixin.polytone.LevelRendererGpuParticlesMixin}). The depth test still works, because Iris uses the main
 * target's depth texture as its depthtex0. The particles are not lit or coloured by the shader pack: they are drawn
 * on the finished picture as they would be without shaders.
 *
 * <p>{@value #ENABLED_KEY}=false in config/vanilla-finest-fixes.properties switches it off. Nothing is compiled
 * against Iris or Polytone: Iris' state is read by name ({@code IrisApi.getInstance().isShaderPackInUse()}) and
 * Polytone's private drawing method is called by name. If either cannot be reached, the module turns itself off and
 * Polytone draws as before.
 */
public final class PolytoneGpuAfterShaders {
    public static final String ENABLED_KEY = ShaderParticles.GPU_FIX_KEY;
    private static final long CHECK_NANOS = 500_000_000L;
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");

    private static volatile boolean disabled;
    private static volatile boolean active;
    private static volatile long checkedAt;
    private static volatile boolean checkedOnce;
    private static boolean loggedDeferring;

    private static Object irisApi;
    private static Method packInUse;
    private static Method render;

    /** The drawing call kept from this frame's Polytone pass, run after Iris' final pass. */
    private static Runnable pending;

    private PolytoneGpuAfterShaders() {}

    /** True while a shader pack is in use and the module is on: Polytone's own pass is then left out. */
    public static boolean deferring() {
        if (disabled) return false;
        long now = System.nanoTime();
        if (!checkedOnce || now - checkedAt >= CHECK_NANOS) check(now);
        return active;
    }

    /** Keeps the drawing call of this frame (render thread only). */
    public static void defer(Runnable draw) {
        pending = draw;
        if (!loggedDeferring) {
            loggedDeferring = true;
            LOGGER.info("Polytone GPU particles module: drawing Polytone's GPU particles after Iris' final pass");
        }
    }

    /** Start of a level frame: drops a call left over from a frame that did not finish. */
    public static void frameStart() {
        pending = null;
    }

    /** After Iris' final pass: draws the kept particles. */
    public static void drawPending() {
        Runnable draw = pending;
        pending = null;
        if (draw == null) return;
        try {
            draw.run();
        } catch (RuntimeException | LinkageError e) {
            disabled = true;
            active = false;
            ShaderParticles.gpuFixTurnedOff();
            LOGGER.warn("Polytone GPU particles module turned itself off: drawing after the shader pack failed ({})", e.toString());
        }
    }

    /** Polytone's private {@code GpuParticles.render(RenderTarget, Vec3, long, float)}, looked up once. */
    public static Method renderMethod(Class<?> gpuParticles) throws ReflectiveOperationException {
        Method m = render;
        if (m == null) {
            m = gpuParticles.getDeclaredMethod("render", com.mojang.blaze3d.pipeline.RenderTarget.class,
                    net.minecraft.world.phys.Vec3.class, long.class, float.class);
            m.setAccessible(true);
            render = m;
        }
        return m;
    }

    /** The module could not do its work; Polytone draws as before from now on. */
    public static void turnOff(Throwable why) {
        disabled = true;
        active = false;
        ShaderParticles.gpuFixTurnedOff();
        LOGGER.warn("Polytone GPU particles module turned itself off: {}", why.toString());
    }

    private static synchronized void check(long now) {
        if (checkedOnce && now - checkedAt < CHECK_NANOS) return;
        try {
            boolean enabled = "true".equalsIgnoreCase(FixesSettings.get(ENABLED_KEY, "true").trim());
            if (packInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, PolytoneGpuAfterShaders.class.getClassLoader());
                irisApi = api.getMethod("getInstance").invoke(null);
                packInUse = api.getMethod("isShaderPackInUse");
            }
            active = enabled && Boolean.TRUE.equals(packInUse.invoke(irisApi));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            active = false;
            ShaderParticles.gpuFixTurnedOff();
            LOGGER.warn("Polytone GPU particles module turned itself off: Iris' shader pack state could not be reached ({})", e.toString());
        }
        checkedAt = now;
        checkedOnce = true;
    }
}
