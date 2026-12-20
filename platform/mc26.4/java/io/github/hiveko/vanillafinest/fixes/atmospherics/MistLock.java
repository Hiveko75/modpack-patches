package io.github.hiveko.vanillafinest.fixes.atmospherics;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One lock around Atmospherics' list of live mist particles (Atmospherics 2.6.9 for 26.4,
 * {@code AmbientMistParticle.ACTIVE}). The list is a plain ArrayList: a new mist particle adds itself in its
 * constructor, and {@code extractAirHaze} (render thread, every frame) and {@code hasNearbyActive} walk it and drop
 * dead entries. With AsyncParticles the particles are made on its own thread, so the render thread could walk the list
 * while it grows, and the game crashed with a ConcurrentModificationException (18 Dec, 26.4.1). Every touch of the
 * list now holds this lock. Reentrant, because the constructor may call {@code hasNearbyActive} while it holds it.
 */
public final class MistLock {
    public static final ReentrantLock LOCK = new ReentrantLock();
    /** Far longer than any walk of the list takes; only a lock that was never released is waited for this long. */
    private static final long WAIT_MILLIS = 2000;
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");

    /**
     * Set when the lock could not be had in time. The mixin takes the lock at the start of a method and lets it go
     * when the method returns, so a method that ends with an exception keeps it. From then on other threads would
     * wait for ever (the game would freeze, not crash), so the first thread that waits too long gives the lock up
     * for the rest of the session: the list is then unguarded again, as it is without this module.
     */
    private static volatile boolean givenUp;

    private MistLock() {}

    public static void lock() {
        if (givenUp) return;
        try {
            if (LOCK.tryLock(WAIT_MILLIS, TimeUnit.MILLISECONDS)) return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return; // this one call goes on without the lock
        }
        if (!givenUp) {
            givenUp = true;
            LOGGER.warn("Atmospherics module turned itself off: its mist particle lock was not released within {} ms "
                    + "(a method that holds it ended with an error); the mist list is unguarded for this session", WAIT_MILLIS);
        }
    }

    /** Releases the lock if this thread holds it (an early return path, or a call made without it, may not). */
    public static void unlock() {
        if (LOCK.isHeldByCurrentThread()) LOCK.unlock();
    }
}
