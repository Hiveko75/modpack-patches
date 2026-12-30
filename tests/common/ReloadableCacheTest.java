package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReloadableCacheTest {
    @Test
    void settingsReloadDetachesPendingResolutions() {
        var before = TrailSettings.current();
        assertSame(before, TrailSettings.current());
        TrailSettings.reload();
        assertNotSame(before, TrailSettings.current());
    }

    @Test
    void reloadDetachesIdleWorkersAndLateWrites() throws Exception {
        var caches = new ReloadableCache<PlayerRules.Settings<Object, Object>>(PlayerRules.Settings::new);
        Object config = new Object();
        try (var worker = Executors.newSingleThreadExecutor()) {
            for (int i = 0; i < 128; i++) {
                var render = caches.get();
                assertSame(render, caches.get());
                assertNull(render.get(config));
                render.put(config, "render");
                var old = worker.submit(caches::get).get(5, TimeUnit.SECONDS);
                assertNotSame(render, old);
                assertNull(old.get(config));
                worker.submit(() -> caches.get().put(config, "worker")).get(5, TimeUnit.SECONDS);
                assertEquals("worker", old.get(config));
                assertEquals("render", render.get(config));

                caches.invalidate();
                var fresh = worker.submit(() -> {
                    old.put(config, "late");
                    return caches.get();
                }).get(5, TimeUnit.SECONDS);
                assertNotSame(old, fresh);
                assertNull(fresh.get(config));
                assertNotSame(render, caches.get());
                assertNull(caches.get().get(config));
            }
        }
    }
}
