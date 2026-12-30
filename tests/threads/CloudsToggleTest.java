package io.github.hiveko.vanillafinest.fixes;

import com.qendolin.betterclouds.config.Config;
import com.qendolin.betterclouds.config.ConfigManager;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import io.github.hiveko.vanillafinest.fixes.clouds.CloudsToggle;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CloudsToggleTest {
    @Test
    void ignoresEarlyClickThenRecoversFromFailureAndSavesEachQueuedToggle() {
        var client = new Minecraft();
        client.player = new LocalPlayer();
        var config = new Config();
        var saved = new ArrayList<Boolean>();
        ConfigClassHandler handler = () -> saved.add(config.enabled);
        var key = mock(KeyMapping.class);
        when(key.consumeClick()).thenReturn(true, false, true, false, true, true, false);
        var loader = mock(FabricLoader.class);
        try (var fabric = mockStatic(FabricLoader.class);
             var platform = mockStatic(Platform.class);
             var manager = mockStatic(ConfigManager.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            platform.when(() -> Platform.registerKey(anyString(), anyString(), anyString())).thenReturn(key);
            manager.when(ConfigManager::isInitialized).thenReturn(false, true);
            manager.when(ConfigManager::instance).thenThrow(new LinkageError("missing dependency")).thenReturn(config);
            manager.when(ConfigManager::handler).thenReturn(handler);
            CloudsToggle.init();
            var event = ClientTickEvents.END_CLIENT_TICK.invoker();
            event.onEndTick(client);
            manager.verify(ConfigManager::instance, never());
            platform.verify(() -> Platform.showOverlay(eq(client), any(Component.class)), never());
            event.onEndTick(client);
            assertTrue(saved.isEmpty());
            platform.verify(() -> Platform.showOverlay(eq(client), any(Component.class)));
            event.onEndTick(client);
            assertEquals(List.of(true, false), saved);
            assertFalse(config.enabled);
            platform.verify(() -> Platform.showOverlay(eq(client), any(Component.class)), times(3));
        }
    }
}
