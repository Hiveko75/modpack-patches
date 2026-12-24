package io.github.hiveko.vanillafinest.fixes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;

/**
 * This mod's id was "vanilla-finest-fixes" until 24 December 2026. Its files in the config folder are taken over once, under the
 * new name: an old one is renamed as long as there is no new one, so settings made with the old version stay. When
 * both are there, the new one counts and the old one is left alone. Two versions never run together: fabric.mod.json
 * says that this mod provides the old id, and Fabric Loader then leaves the older jar out.
 */
final class OldFiles {
    private static final String OLD = "vanilla-finest-fixes";
    private static final String NEW = "modpack-patches";
    /** What follows the id in the names. */
    private static final String[] ENDINGS = {".properties"};

    private OldFiles() {}

    /** Renames the old files in {@code config}; called before the settings are read for the first time. */
    static void takeOver(Path config, Logger logger) {
        for (String ending : ENDINGS) {
            Path old = config.resolve(OLD + ending);
            Path now = config.resolve(NEW + ending);
            try {
                if (!Files.exists(old) || Files.exists(now)) continue;
                Files.move(old, now);
                logger.info("Settings of the mod's old name taken over: {} is now {}", old.getFileName(), now.getFileName());
            } catch (IOException | SecurityException e) {
                logger.warn("Could not rename {} to {} ({}); it is not used", old.getFileName(), now.getFileName(), e.toString());
            }
        }
    }
}
