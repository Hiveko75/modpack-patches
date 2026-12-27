package io.github.hiveko.vanillafinest.fixes.performance;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Checked at mixin selection. No optional library classes in the selection path.
 *
 * <p>26.2 has one preload, the flight classes. The pipeline preloads of the newer versions have nothing to call here:
 * this game version has no {@code RenderSystem.getCompiledPipelineNullable} and another post chain cache.
 */
public record PerformanceOptions(boolean flightClasses, boolean cameraSections) {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");

    static boolean flag(String name, boolean fallback) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, Boolean.toString(fallback)).trim());
    }

    public static final PerformanceOptions ACTIVE = read();

    boolean preload() {
        return flightClasses;
    }

    private static PerformanceOptions read() {
        boolean flight = flag("flightClasses", true) && matches("minecraft", "26.2",
                "net/minecraft/client/Minecraft.class",
                "9684F0E0874BC61AD47DD242C1F18482810A51DFA65A48FC27D129FBC69D31BB");
        boolean camera = flag("cameraSections", true);
        camera = camera && matches("minecraft", "26.2",
                "net/minecraft/client/SectionUpdateTracker.class",
                "E39F4D07E88E51C4971A5D47895D24614D8F8B460F79CBD1CEE8D699184FAA1B",
                "net/minecraft/client/SectionUpdateTracker$SectionDirtyState.class",
                "6A22A7DF4DE8105A143C5FEEF5F2FFA2B12CA73CC5E72E4D184044C69CEB920E",
                "net/minecraft/client/RotatingSectionStorage.class",
                "2FDD7BACB4898BFBAD8B7CE0FC8DC4DAC385FD7480BD2834EB75539C170BD94B",
                "net/minecraft/client/RotatingSectionStorage$Node.class",
                "4CEAF219202470EBACDF7AA1BB2F884E7EF5DC9B18A8B376AE46AF7B2F8048E5");
        return new PerformanceOptions(flight, camera);
    }

    static boolean matches(String id, String expected, String... files) {
        var mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (mod == null || !expected.equals(mod.getMetadata().getVersion().getFriendlyString())) {
            LOG.warn("Skipping performance patch for {}. Expected {}.", id, expected);
            return false;
        }
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (int i = 0; i < files.length; i += 2) {
                var path = mod.findPath(files[i]);
                if (path.isEmpty() || !HexFormat.of().formatHex(digest.digest(
                        Files.readAllBytes(path.get()))).equalsIgnoreCase(files[i + 1])) {
                    LOG.warn("Skipping performance patch for {}. Unrecognized class {}.", id, files[i]);
                    return false;
                }
            }
            return true;
        } catch (IOException | NoSuchAlgorithmException | SecurityException e) {
            LOG.warn("Skipping " + id + " performance patch. Cannot verify class files.", e);
            return false;
        }
    }
}
