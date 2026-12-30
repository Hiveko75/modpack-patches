package io.github.hiveko.vanillafinest.fixes.performance;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.TreeSet;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Checked at mixin selection. No optional library classes in the selection path. */
final class PerformanceChecks {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");
    private PerformanceChecks() {}

    static boolean flag(String name, boolean fallback) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, Boolean.toString(fallback)).trim());
    }

    /**
     * As {@link #matches}, for a mod of which two builds with the same version are accepted. The second set is tried
     * first and without a warning; if it does not fit, the first is checked the usual way.
     */
    static boolean matchesEither(String id, String expected, String[] released, String[] testBuild) {
        var mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (mod != null && expected.equals(mod.getMetadata().getVersion().getFriendlyString())) {
            try {
                var digest = MessageDigest.getInstance("SHA-256");
                boolean fits = true;
                for (int i = 0; fits && i < testBuild.length; i += 2) {
                    var path = mod.findPath(testBuild[i]);
                    fits = path.isPresent() && HexFormat.of().formatHex(digest.digest(
                            Files.readAllBytes(path.get()))).equalsIgnoreCase(testBuild[i + 1]);
                }
                if (fits) {
                    LOG.info("Recognised the test build of {} {}.", id, expected);
                    return true;
                }
            } catch (IOException | NoSuchAlgorithmException | SecurityException e) {
                // fall through to the usual check, which reports it
            }
        }
        return matches(id, expected, released);
    }

    static boolean matches(String id, String expected, String... files) {
        return matches(id, Set.of(expected), files);
    }

    /** As above, for a mod of which several versions have the same class files. */
    static boolean matches(String id, Set<String> versions, String... files) {
        var mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (mod == null || !versions.contains(mod.getMetadata().getVersion().getFriendlyString())) {
            LOG.warn("Skipping performance patch for {}. Expected {}.", id, String.join(" or ", new TreeSet<>(versions)));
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
