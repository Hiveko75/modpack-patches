package io.github.hiveko.vanillafinest.fixes.atmospherics;

import java.util.concurrent.locks.ReentrantLock;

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

    private MistLock() {}

    public static void lock() {
        LOCK.lock();
    }

    /** Releases the lock if this thread holds it (an early return path may not have taken it). */
    public static void unlock() {
        if (LOCK.isHeldByCurrentThread()) LOCK.unlock();
    }
}
