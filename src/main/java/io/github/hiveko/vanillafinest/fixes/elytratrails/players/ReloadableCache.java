package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * Each worker owns its mutable cache. A reload detaches even idle workers' values
 * without touching a map in use. An in-flight operation can only finish on its old map.
 */
public final class ReloadableCache<T> {
    private static final class Slot<T> {
        volatile T value;
    }

    private final Supplier<T> factory;
    private final ThreadLocal<Slot<T>> local = ThreadLocal.withInitial(Slot::new);
    // Workers own the slots. The registry must not retain terminated threads' caches.
    private final Set<Slot<T>> slots = Collections.newSetFromMap(new WeakHashMap<>());

    public ReloadableCache(Supplier<T> factory) {
        this.factory = factory;
    }

    public T get() {
        Slot<T> slot = local.get();
        T value = slot.value;
        return value != null ? value : initialize(slot);
    }

    private synchronized T initialize(Slot<T> slot) {
        T value = factory.get();
        slots.add(slot);
        slot.value = value;
        return value;
    }

    public synchronized void invalidate() {
        for (Slot<T> slot : slots) slot.value = null;
        slots.clear();
        local.remove();
    }
}
