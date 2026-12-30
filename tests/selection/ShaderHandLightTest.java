package io.github.hiveko.vanillafinest.fixes.lights;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static io.github.hiveko.vanillafinest.fixes.lights.ShaderHandLight.OURS_KEY;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShaderHandLightTest {
    @Test
    void recordsOwnershipBeforeSwitchingAndClearsItOnlyAfterRestoring(@TempDir Path config) throws Exception {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            FixesSettings.set("unrelated", "keep");
            var changes = new ArrayList<Boolean>();
            ShaderHandLight.LightSetter light = value -> {
                assertEquals("true", FixesSettings.get(OURS_KEY, "false"));
                changes.add(value);
            };
            assertTrue(ShaderHandLight.sync(true, true, light));
            assertTrue(ShaderHandLight.sync(true, false, light));
            var written = new Properties();
            try (var input = Files.newInputStream(FixesSettings.file())) {
                written.load(input);
            }
            assertEquals("true", written.getProperty(OURS_KEY));
            assertEquals("keep", written.getProperty("unrelated"));
            assertTrue(ShaderHandLight.sync(false, false, light));
            assertEquals("false", FixesSettings.get(OURS_KEY, "missing"));
            assertTrue(ShaderHandLight.sync(true, false, light));
            assertTrue(ShaderHandLight.sync(false, false, light));
            assertEquals(List.of(false, true), changes);
        }
    }

    @Test
    void failedSaveLeavesLightOnAndFailedClearStillRestoresIt(@TempDir Path config) throws Exception {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            var changes = new ArrayList<Boolean>();
            // An incomplete Unicode escape makes the fresh merge fail on every platform.
            String unfinished = "other=\\u12";
            for (boolean owned : new boolean[]{false, true}) {
                Files.deleteIfExists(FixesSettings.file());
                assertTrue(FixesSettings.trySet(OURS_KEY, Boolean.toString(owned)));
                Files.writeString(FixesSettings.file(), unfinished);
                assertFalse(ShaderHandLight.sync(!owned, !owned, changes::add));
                assertEquals(unfinished, Files.readString(FixesSettings.file()));
                assertEquals(owned ? List.of(true) : List.of(), changes);
            }
        }
    }
}
