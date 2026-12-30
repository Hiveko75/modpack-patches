package io.github.hiveko.vanillafinest.fixes.atmospherics;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
    private static final ReentrantLock LOCK = new ReentrantLock();

    private MistLock() {}

    /** Wait even on interruption, preserving the interrupt flag and any outer hold. */
    public static <T> T call(Operation<T> operation, Object... args) {
        LOCK.lock();
        try {
            return operation.call(args);
        } finally {
            LOCK.unlock();
        }
    }
}
