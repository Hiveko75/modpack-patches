package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.lang.reflect.Modifier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CountsTest {
    @Test
    void concurrentDiagnosticEventsAreCountedOnce() throws Exception {
        var field = Counts.class.getDeclaredField("hits");
        assertTrue(Modifier.isPrivate(field.getModifiers()));
        field.setAccessible(true);
        long initial = field.getLong(null);
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 4; i++) {
                pool.execute(() -> {
                    for (int j = 0; j < 1000; j++) Counts.settingsHit();
                });
            }
            pool.shutdown();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
            assertEquals(initial + 4000, field.getLong(null));
        } finally {
            field.setLong(null, initial);
        }
    }
}
