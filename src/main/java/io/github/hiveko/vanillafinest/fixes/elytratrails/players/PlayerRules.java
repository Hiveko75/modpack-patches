package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/** Rules shared by the independent 26.3 probes and their standalone tests. */
public final class PlayerRules {
    private PlayerRules() {}

    // Skip only after the caller has checked the original server and replay rules.
    public static boolean grounded(boolean local, boolean server, boolean replay, boolean flying) {
        return !flying && (local || server || replay);
    }

    /** Lazy so that landing and sampling stay in their original order. */
    public static <T> Iterator<T> filter(Iterator<T> source, Predicate<T> keep) {
        return new Iterator<>() {
            private boolean ready;
            private T next;

            public boolean hasNext() {
                while (!ready && source.hasNext()) {
                    T value = source.next();
                    if (keep.test(value)) {
                        next = value;
                        ready = true;
                    }
                }
                return ready;
            }

            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                ready = false;
                T result = next;
                next = null;
                return result;
            }
        };
    }

    /** Both the speed record and the merged emitter list are read only after the point guard. */
    public static boolean needsPointData(boolean recording) { return recording; }

    /** Only immutable input and result records. No player, entity id or level as a key. */
    public static final class Settings<K, V> {
        private final IdentityHashMap<K, V> entries = new IdentityHashMap<>();
        public V get(K config) { return entries.get(config); }
        public void put(K config, V value) {
            if (entries.size() >= 128) entries.clear();
            entries.put(config, value);
        }
    }

    /** A wing state may be consumed only once in the same player's sampling call. */
    public static final class Extraction<S> {
        private Object sampler, player, renderer;
        private float partial;
        private S state;

        public void remember(Object sampler, Object player, Object renderer, float partial, S state) {
            this.sampler = sampler;
            this.player = player;
            this.renderer = renderer;
            this.partial = partial;
            this.state = state;
        }

        public S take(Object sampler, Object player, Object renderer, float partial) {
            S result = this.sampler == sampler && this.player == player && this.renderer == renderer
                    && this.partial == partial ? state : null;
            clear();
            return result;
        }

        public void clear() {
            sampler = player = renderer = state = null;
        }
    }
}
