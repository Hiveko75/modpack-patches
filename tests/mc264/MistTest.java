package io.github.hiveko.vanillafinest.fixes.atmospherics;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

class MistTest {
    @Test
    void nestedFailureAndInterruptedWaiter() throws Exception {
        var started = new CountDownLatch(1);
        var waiter = new FutureTask<>(() -> {
            Thread.currentThread().interrupt();
            started.countDown();
            return MistLock.<Boolean>call(args -> Thread.currentThread().isInterrupted());
        });
        assertThrows(IllegalStateException.class, () -> MistLock.call(outer -> {
            assertThrows(IllegalArgumentException.class, () -> MistLock.call(inner -> {
                throw new IllegalArgumentException();
            }));
            Thread.startVirtualThread(waiter);
            assertDoesNotThrow(() -> { assertTrue(started.await(5, TimeUnit.SECONDS)); });
            assertThrows(TimeoutException.class, () -> waiter.get(100, TimeUnit.MILLISECONDS));
            throw new IllegalStateException();
        }));
        assertTrue(waiter.get(5, TimeUnit.SECONDS));
    }
}
