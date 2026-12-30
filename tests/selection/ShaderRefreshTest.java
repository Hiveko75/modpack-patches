package io.github.hiveko.vanillafinest.fixes.shaders;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static io.github.hiveko.vanillafinest.fixes.shaders.ShaderParticles.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShaderRefreshTest {
    private static final long INTERVAL = 500_000_000L;
    private static final String RAIN = "minecraft:rain";
    private static final String HAZE = "vf_atmosphere:nether_haze";

    @Test
    void refreshReplacesGeneralAndPerPackRulesAtTheBoundary(@TempDir Path config) {
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        var api = mock(IrisApi.class);
        try (var fabric = mockStatic(FabricLoader.class); var iris = mockStatic(Iris.class);
             var provider = mockStatic(IrisApi.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            provider.when(IrisApi::getInstance).thenReturn(api);
            iris.when(Iris::getCurrentPackName).thenReturn("Bliss.zip");
            FixesSettings.set(IDS_KEY, " " + HAZE + ", , smoke, smoke ");
            FixesSettings.set(BY_PACK_KEY, "Bliss=rain;Other=splash");
            FixesSettings.set(ENABLED_KEY, " TRUE ");

            long now = System.nanoTime();
            assertFalse(hiddenId(null));
            assertFalse(hidden(null));
            assertFalse(hiddenId(HAZE, now));
            when(api.isShaderPackInUse()).thenReturn(true);
            assertFalse(hiddenId(HAZE, now + INTERVAL - 1));
            now += INTERVAL;
            assertTrue(hiddenId(HAZE, now));
            assertTrue(hiddenId("minecraft:smoke", now));
            assertTrue(hiddenId(RAIN, now));
            assertFalse(hiddenId("minecraft:splash", now));

            iris.when(Iris::getCurrentPackName).thenReturn("Other");
            FixesSettings.set(IDS_KEY, "");
            assertTrue(hiddenId(RAIN, now + INTERVAL - 1));
            now += INTERVAL;
            assertFalse(hiddenId(HAZE, now));
            assertFalse(hiddenId(RAIN, now));
            assertTrue(hiddenId("minecraft:splash", now));

            FixesSettings.set(IDS_KEY, "rain");
            iris.when(Iris::getCurrentPackName).thenReturn(null);
            now += INTERVAL;
            assertFalse(hiddenId("minecraft:splash", now));
            assertTrue(hiddenId(RAIN, now));
            FixesSettings.set(ENABLED_KEY, "false");
            now += INTERVAL;
            assertFalse(hiddenId(RAIN, now));
            FixesSettings.set(ENABLED_KEY, "true");
            when(api.isShaderPackInUse()).thenReturn(false);
            assertFalse(hiddenId(RAIN, now + INTERVAL));
        }
    }
}
