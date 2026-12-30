package io.github.hiveko.vanillafinest.fixes;

import io.github.hiveko.vanillafinest.fixes.clouds.CloudsToggle;
import io.github.hiveko.vanillafinest.fixes.elytratrails.WorldEntryWarmUp;
import io.github.hiveko.vanillafinest.fixes.lights.ShaderHandLight;
import io.github.hiveko.vanillafinest.fixes.skinshuffle.PreviewHead;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Separate JVM. Production hooks run against small game fixtures and the real Fabric tick event. */
class ThreadOwnershipTest {
    private static void onWorker(Runnable action) throws Exception {
        try (var worker = Executors.newSingleThreadExecutor()) {
            worker.submit(action).get(10, TimeUnit.SECONDS);
        }
    }

    private static void assertInactive() {
        assertFalse(PreviewHead.active());
        assertEquals(0f, PreviewHead.yaw());
        assertEquals(0f, PreviewHead.pitch());
    }

    @Test
    void workerCannotReadReplaceOrEndTheRenderersPreview() throws Exception {
        var living = new LivingEntityRenderState();
        living.yRot = 225f;
        living.xRot = -32f;
        var preview = new GuiEntityRenderState(living);
        assertInactive();
        try {
            onWorker(() -> PreviewHead.begin(preview));
            assertInactive();
            PreviewHead.begin(preview);
            assertTrue(PreviewHead.active());
            onWorker(() -> {
                assertInactive();
                PreviewHead.begin(new GuiEntityRenderState(new LivingEntityRenderState()));
                PreviewHead.end();
            });
            assertTrue(PreviewHead.active());
            assertEquals(-135f, PreviewHead.yaw());
            assertEquals(-32f, PreviewHead.pitch());
        } finally {
            PreviewHead.end();
        }
        assertInactive();
    }

    @Test
    void unrelatedAndEntityBackedPicturesClearThePreviousPreview() {
        var living = new LivingEntityRenderState();
        var preview = new GuiEntityRenderState(living);
        try {
            PreviewHead.begin(preview);
            assertTrue(PreviewHead.active());
            PreviewHead.begin(new GuiEntityRenderState(new EntityRenderState()));
            assertInactive();
            PreviewHead.begin(preview);
            PreviewHead.begin(new Object());
            assertInactive();
            PreviewHead.begin(preview);
            living.entity = new Object();
            PreviewHead.begin(preview);
            assertInactive();
        } finally {
            PreviewHead.end();
        }
    }

    @Test
    void workerTicksNeitherPollKeysNorAdvanceTheLightInterval(@TempDir Path config) throws Exception {
        var client = new Minecraft();
        var key = new KeyMapping();
        var loader = mock(FabricLoader.class);
        when(loader.getConfigDir()).thenReturn(config);
        try (var fabric = mockStatic(FabricLoader.class); var platform = mockStatic(Platform.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            platform.when(() -> Platform.registerKey(anyString(), anyString(), anyString())).thenReturn(key);
            CloudsToggle.init();
            ShaderHandLight.init();
            var event = ClientTickEvents.END_CLIENT_TICK.invoker();
            try (var settings = mockStatic(FixesSettings.class)) {
                settings.when(() -> FixesSettings.get(ShaderHandLight.ENABLED_KEY, "true")).thenReturn("false");
                onWorker(() -> event.onEndTick(client));
                assertEquals(0, key.polls);
                for (int i = 0; i < 9; i++) event.onEndTick(client);
                assertEquals(9, key.polls);
                settings.verifyNoInteractions();
                event.onEndTick(client);
                assertEquals(10, key.polls);
                settings.verify(() -> FixesSettings.get(ShaderHandLight.ENABLED_KEY, "true"));
            }
        }
    }

    @Test
    void workerCannotConsumeTheOneDecisionPerPlayer() throws Exception {
        var client = new Minecraft();
        var loader = mock(FabricLoader.class);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            assertFalse(WorldEntryWarmUp.due(client));
            var player = new LocalPlayer();
            client.player = player;
            assertFalse(WorldEntryWarmUp.due(client));
            client.level = new ClientLevel();
            player.tickCount = 60;
            onWorker(() -> assertFalse(WorldEntryWarmUp.due(client)));
            assertEquals(0, player.aliveChecks);
            assertFalse(WorldEntryWarmUp.due(client));
            assertEquals(1, player.aliveChecks);
            assertFalse(WorldEntryWarmUp.due(client));
            assertEquals(1, player.aliveChecks);

            var late = new LocalPlayer();
            late.tickCount = 61;
            client.player = late;
            assertFalse(WorldEntryWarmUp.due(client));
            assertEquals(0, late.aliveChecks);
            var replacement = new LocalPlayer();
            replacement.spectator = true;
            client.player = replacement;
            assertFalse(WorldEntryWarmUp.due(client));
            assertEquals(1, replacement.aliveChecks);
        }
    }
}
