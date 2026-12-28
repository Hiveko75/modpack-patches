package io.github.hiveko.vanillafinest.fixes;

import java.util.Arrays;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional Fabric entrypoint. Owners ask once at startup or reload, never during drawing.
 * Flight group selection is independent of performance.enabled, just as in FlightWarmUp.
 */
public final class PreloadPolicy implements Predicate<String> {
    @Override public boolean test(String feature) {
        return switch (feature) {
            case "motion", "emf" -> Arrays.stream(FixesSettings.get("flight.preload", "all").split(","))
                    .map(String::strip).anyMatch(group -> group.equals("all") || group.equals(feature));
            case "emf.poses" -> ModuleCheck.matches("emf_compat_core.poses");
            case "touch", "fxaaPreload", "skyFadePipelines", "terrainPipelines" ->
                    !FabricLoader.getInstance().isModLoaded("vf_frame_trials")
                    && enabled("enabled") && enabled(feature);
            default -> true;
        };
    }

    private static boolean enabled(String name) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, "true").trim());
    }
}
