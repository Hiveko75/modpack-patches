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
 * <p>26.1.2 has one preload, the flight classes. The pipeline preloads of the newer versions have nothing to call here:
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
        boolean flight = flag("flightClasses", true) && matches("minecraft", "26.1.2",
                "net/minecraft/client/Minecraft.class",
                "AC3890B42C594A1FF7BF3C3EC945C85CCCBD8CB076711D55A20181ED3DD99A7A");
        boolean camera = false;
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
