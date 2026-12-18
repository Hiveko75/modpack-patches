package io.github.hiveko.vanillafinest.fixes.asyncparticles;

import java.lang.reflect.Field;

import io.github.hiveko.vanillafinest.fixes.VanillaFinestFixes;

/**
 * Iris' switch for its extended vertex formats, {@code ImmediateState.skipExtension} (a {@code ThreadLocal<Boolean>},
 * Iris 1.12.5). While it is true on a thread, Iris' {@code MixinRenderPipeline} hands out a pipeline's own vertex
 * formats instead of the extended ones. Read by name once, so the module also runs without Iris or with an Iris that
 * doesn't have it; then {@link #flag()} is null and nothing is changed.
 */
public final class IrisFormatExtension {
    private static final ThreadLocal<Boolean> SKIP = find();

    private IrisFormatExtension() {}

    public static ThreadLocal<Boolean> flag() {
        return SKIP;
    }

    @SuppressWarnings("unchecked")
    private static ThreadLocal<Boolean> find() {
        try {
            Field field = Class.forName("net.irisshaders.iris.vertices.ImmediateState").getField("skipExtension");
            if (field.get(null) instanceof ThreadLocal<?> local) {
                VanillaFinestFixes.LOGGER.info("AsyncParticles module: Iris' extended particle format is left out of AsyncParticles' GPU pipelines");
                return (ThreadLocal<Boolean>) local;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // No Iris, or an Iris without the switch (1.12.4 and older don't extend the particle format).
        }
        return null;
    }
}
