package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.flag;
import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;

/**
 * Checked at mixin selection. No optional library classes in the selection path.
 *
 * <p>26.1.2 has one preload, the flight classes. The pipeline preloads of the newer versions have nothing to call here:
 * this game version has no {@code RenderSystem.getCompiledPipelineNullable} and another post chain cache.
 */
public record PerformanceOptions(boolean flightClasses, boolean cameraSections) {

    public static final PerformanceOptions ACTIVE = read();

    boolean preload() {
        return flightClasses;
    }

    private static PerformanceOptions read() {
        boolean flight = flag("flightClasses", true) && matches("minecraft", "26.1.2",
                "net/minecraft/client/Minecraft.class",
                "AC3890B42C594A1FF7BF3C3EC945C85CCCBD8CB076711D55A20181ED3DD99A7A");
        boolean camera = false;
        return new PerformanceOptions(flight, camera);
    }
}
