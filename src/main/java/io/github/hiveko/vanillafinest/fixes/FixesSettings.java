package io.github.hiveko.vanillafinest.fixes;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The mod's own settings, in config/modpack-patches.properties. One file for all modules:
 * every write keeps the keys of the other modules. The file is read again when it changed on disk, so
 * an edit by hand counts without a restart where the module reads its setting each time.
 */
public final class FixesSettings {
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");
    private static final String COMMENT = "Modpack Patches settings";
    private static Properties props;
    private static final long CHECK_NS = Boolean.getBoolean("vf.settings.pollEveryRead") ? 0 : 500_000_000L;
    private static long checkedAt;
    private static Stamp loadedStamp;
    private record Stamp(java.nio.file.attribute.FileTime modified, long size) {}

    static {
        OldFiles.takeOver(FabricLoader.getInstance().getConfigDir(), LOGGER);
    }

    private FixesSettings() {}

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("modpack-patches.properties");
    }

    /** The value of a key, or the fallback when the key is not in the file. */
    public static synchronized String get(String key, String fallback) {
        return load().getProperty(key, fallback);
    }

    /** True when the key is in the file (even with an empty value). */
    public static synchronized boolean has(String key) {
        return load().containsKey(key);
    }

    public static void set(String key, String value) {
        trySet(key, value);
    }

    /** Merge with a fresh disk read and report whether the write completed. */
    public static synchronized boolean trySet(String key, String value) {
        Path file = file();
        Properties next;
        try {
            next = read(file);
            next.setProperty(key, value == null ? "" : value);
            store(file, next);
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Could not update {}", file, e);
            return false;
        }
        props = next;
        // The replacement already succeeded. A metadata failure only invalidates the cache.
        try {
            loadedStamp = stamp(file);
        } catch (IOException e) {
            loadedStamp = null;
            LOGGER.warn("Could not read the timestamp of {}", file, e);
        }
        checkedAt = System.nanoTime();
        return true;
    }

    static void store(Path file, Properties next) throws IOException {
        Path target = Files.isSymbolicLink(file) ? file.toRealPath() : file;
        if (Files.exists(target) && !Files.isWritable(target)) {
            throw new java.nio.file.AccessDeniedException(target.toString());
        }
        Files.createDirectories(target.getParent());
        Path pending = Files.createTempFile(target.getParent(), "modpack-patches-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(pending)) {
                next.store(out, COMMENT);
            }
            // Fail safely if this filesystem cannot replace the file atomically.
            Files.move(pending, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException failure) {
            try {
                Files.deleteIfExists(pending);
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private static Properties load() {
        long now = System.nanoTime();
        if (props != null && now - checkedAt < CHECK_NS) return props;
        checkedAt = now;
        Path file = file();
        try {
            Stamp current = stamp(file);
            if (props == null || !java.util.Objects.equals(current, loadedStamp)) {
                props = current == null ? new Properties() : read(file);
                loadedStamp = current;
            }
        } catch (IOException | IllegalArgumentException e) {
            // Keep the last good settings during an incomplete edit.
            LOGGER.warn("Could not read {}", file, e);
            if (props == null) props = new Properties();
        }
        return props;
    }

    private static Properties read(Path file) throws IOException {
        Properties result = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            result.load(in);
        } catch (java.nio.file.NoSuchFileException absent) {
            // Defaults are implicit. Only an explicit change creates a file.
        }
        return result;
    }

    private static Stamp stamp(Path file) throws IOException {
        if (!file.toFile().isFile()) return null;
        var a = Files.readAttributes(file, java.nio.file.attribute.BasicFileAttributes.class);
        return new Stamp(a.lastModifiedTime(), a.size());
    }
}
