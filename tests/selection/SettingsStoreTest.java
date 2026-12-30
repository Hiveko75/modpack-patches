package io.github.hiveko.vanillafinest.fixes;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SettingsStoreTest {
    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    void replacementPreservesRelativeSettingsLink(@TempDir Path config) throws Exception {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            Path target = Files.createDirectories(config.resolve("shared")).resolve("settings.properties");
            Files.writeString(target, "other=keep\n");
            Path link = Files.createSymbolicLink(FixesSettings.file(), config.relativize(target));
            assertTrue(FixesSettings.trySet("added", "value"));
            assertTrue(Files.isSymbolicLink(link));
            assertTrue(Files.isSameFile(link, target));
            var disk = new Properties();
            try (var input = Files.newInputStream(target)) {
                disk.load(input);
            }
            assertEquals("keep", disk.getProperty("other"));
            assertEquals("value", disk.getProperty("added"));
        }
    }

    @Test
    void interruptedStoreLeavesOriginalBytesAndNoTemporaryFile(@TempDir Path config) throws Exception {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            Path file = FixesSettings.file();
            Files.writeString(file, "existing=untouched\n");
            var broken = new Properties() {
                @Override public void store(OutputStream out, String comments) throws IOException {
                    out.write(42);
                    throw new IOException("simulated interrupted write");
                }
            };
            var failure = assertThrows(IOException.class, () -> FixesSettings.store(file, broken));
            assertEquals("simulated interrupted write", failure.getMessage());
            assertEquals("existing=untouched\n", Files.readString(file));
            try (var files = Files.list(config)) {
                assertEquals(1, files.count());
            }
            assertTrue(FixesSettings.trySet("added", "value"));
            var disk = new Properties();
            try (var input = Files.newInputStream(file)) {
                disk.load(input);
            }
            assertEquals("untouched", disk.getProperty("existing"));
            assertEquals("value", disk.getProperty("added"));
        }
    }
}
