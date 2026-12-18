package io.github.hiveko.vanillafinest.fixes.asyncparticles;

import java.lang.reflect.Method;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AsyncParticles' GPU acceleration while an Iris shader pack is in use (26.4, AsyncParticles 26.4.2.0, Iris 1.12.5).
 * <p>
 * Iris 1.12.5 gives particles an extended vertex format while a shader pack is in use (Minecraft's particle format
 * plus an {@code mc_Entity} attribute, {@code IrisVertexFormats.PARTICLE}; Iris 1.12.4 and older had none). It does
 * this by answering {@code RenderPipeline.getVertexFormatBinding} with the extended format during world rendering.
 * AsyncParticles' GPU drawing ({@code GpuParticlePipelines.of}) only accepts Minecraft's own particle format and
 * throws "Invalid vertex format", so the game crashed as soon as a GPU-drawn particle was on screen with any shader
 * pack (18 Dec, 26.4.1, Mellow in the End).
 * <p>
 * While a shader pack is in use, AsyncParticles is told that GPU acceleration is off, so it draws particles the
 * normal way, which Iris extends correctly; without a shader pack GPU acceleration stays as set. AsyncParticles' own
 * settings screen changes this setting during play without a restart, so switching at run time is something the
 * mod already handles. Iris' state is read by name ({@code IrisApi.getInstance().isShaderPackInUse()}) at most every
 * quarter second; if it cannot be read, the module turns itself off and AsyncParticles works as set.
 */
public final class GpuParticlesWithShaders {
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");
    private static final long CHECK_NANOS = 250_000_000L;

    private static volatile boolean disabled;
    private static volatile boolean packInUse;
    private static volatile long checkedAt;
    private static volatile boolean checkedOnce;
    private static Object irisApi;
    private static Method isShaderPackInUse;

    private GpuParticlesWithShaders() {}

    /** Whether GPU acceleration has to be reported as off right now (a shader pack is in use). */
    public static boolean forceOff() {
        if (disabled) return false;
        long now = System.nanoTime();
        if (!checkedOnce || now - checkedAt >= CHECK_NANOS) check(now);
        return packInUse;
    }

    private static synchronized void check(long now) {
        if (checkedOnce && now - checkedAt < CHECK_NANOS) return;
        try {
            if (isShaderPackInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true,
                        GpuParticlesWithShaders.class.getClassLoader());
                irisApi = api.getMethod("getInstance").invoke(null);
                isShaderPackInUse = api.getMethod("isShaderPackInUse");
            }
            boolean inUse = Boolean.TRUE.equals(isShaderPackInUse.invoke(irisApi));
            if (inUse != packInUse || !checkedOnce) {
                LOGGER.info("AsyncParticles module: GPU acceleration {} ({})", inUse ? "held off" : "as set",
                        inUse ? "a shader pack is in use" : "no shader pack");
            }
            packInUse = inUse;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            packInUse = false;
            LOGGER.warn("AsyncParticles module turned itself off: Iris' shader pack state could not be read ({})", e.toString());
        }
        checkedAt = now;
        checkedOnce = true;
    }
}
