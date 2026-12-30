package io.github.hiveko.vanillafinest.fixes.lights;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import static io.github.hiveko.vanillafinest.fixes.lights.ShaderHandLight.OURS_KEY;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShaderHandLightTest {
    private MockedStatic<FabricLoader> fabric;
    private final ShaderHandLight controller = new ShaderHandLight();
    private final TestLight light = new TestLight();

    private static final class TestLight implements ShaderHandLight.Light {
        boolean on = true;
        final List<Boolean> changes = new ArrayList<>();

        @Override public boolean isOn() { return on; }

        @Override public void set(boolean value) {
            assertEquals("true", FixesSettings.get(OURS_KEY, "false"));
            changes.add(value);
            on = value;
        }
    }

    @BeforeEach
    void configure(@TempDir Path config) {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        fabric = mockStatic(FabricLoader.class);
        fabric.when(FabricLoader::getInstance).thenReturn(loader);
        assertTrue(FixesSettings.trySet("unrelated", "keep"));
    }

    @AfterEach
    void closeLoader() {
        fabric.close();
    }

    private static Properties disk() throws IOException {
        var written = new Properties();
        try (var input = Files.newInputStream(FixesSettings.file())) {
            written.load(input);
        }
        return written;
    }

    @Test
    void recordsOwnershipBeforeSwitchingAndClearsItOnlyAfterRestoring() throws Exception {
        assertTrue(controller.sync(true, light));
        assertTrue(controller.sync(true, light));
        assertEquals("true", disk().getProperty(OURS_KEY));
        assertEquals("keep", disk().getProperty("unrelated"));
        assertTrue(new ShaderHandLight().sync(false, light));
        assertEquals("false", disk().getProperty(OURS_KEY));
        light.on = false;
        assertTrue(controller.sync(true, light));
        assertTrue(controller.sync(false, light));
        assertEquals(List.of(false, true), light.changes);
    }

    @Test
    void failedSaveLeavesLightOn() throws Exception {
        String unfinished = "other=\\u12";
        Files.writeString(FixesSettings.file(), unfinished);
        assertFalse(controller.sync(true, light));
        assertEquals(unfinished, Files.readString(FixesSettings.file()));
        assertTrue(light.changes.isEmpty());
    }

    @Test
    void failedClearRetriesWithoutOverridingAManualChange() throws Exception {
        assertTrue(controller.sync(true, light));
        var file = FixesSettings.file();
        String saved = Files.readString(file);
        Files.writeString(file, "other=\\u12");
        assertFalse(controller.sync(false, light));
        assertTrue(light.on);
        light.on = false;
        Files.writeString(file, saved);
        for (int i = 0; i < 200; i++) controller.tick();
        assertEquals("false", disk().getProperty(OURS_KEY));
        assertTrue(new ShaderHandLight().sync(false, light));
        assertFalse(light.on);
        assertEquals(List.of(false, true), light.changes);
    }

    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void throwingSetterKeepsOwnershipOnlyWhileOff(boolean shaders, boolean applied) throws Exception {
        if (!shaders) assertTrue(controller.sync(true, light));
        var failure = new ReflectiveOperationException("setter failed");
        ShaderHandLight.Light broken = new ShaderHandLight.Light() {
            @Override public boolean isOn() { return light.on; }
            @Override public void set(boolean value) throws ReflectiveOperationException {
                if (applied) light.set(value);
                throw failure;
            }
        };
        assertSame(failure, assertThrows(ReflectiveOperationException.class, () -> controller.sync(shaders, broken)));
        assertEquals(Boolean.toString(!light.on), disk().getProperty(OURS_KEY));
        assertTrue(new ShaderHandLight().sync(false, light));
        assertTrue(light.on);
    }

    @Test
    void failedReadbackPreservesMarkerAndOriginalFailure() throws Exception {
        var broken = mock(ShaderHandLight.Light.class);
        when(broken.isOn()).thenReturn(true).thenThrow(new IllegalStateException("unknown state"));
        var failure = new LinkageError("setter unavailable");
        doThrow(failure).when(broken).set(false);
        assertSame(failure, assertThrows(LinkageError.class, () -> controller.sync(true, broken)));
        assertEquals(1, failure.getSuppressed().length);
        assertEquals("true", disk().getProperty(OURS_KEY));
    }
}
