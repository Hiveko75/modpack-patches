package io.github.hiveko.vanillafinest.fixes.performance;

import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.*;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import java.util.function.BiFunction;
import java.util.function.LongFunction;

/**
 * Read-only adapter for DataLayerStorageMap's concrete fastutil field.
 * The pinned visible-map paths call get(long) and containsKey(long).
 * Each page is an ordinary map, private and never mutated after publication.
 */
final class LightSnapshot<V> extends Long2ObjectOpenHashMap<V> {
    private static final int COUNT = 1024;
    private final Long2ObjectOpenHashMap<V>[] pages;

    private LightSnapshot(Long2ObjectOpenHashMap<V>[] pages, int entries) {
        super(0);
        this.pages = pages;
        this.size = entries;
    }

    // Group vertical neighbors. Keep the entire section key inside the page, including Y.
    private static int index(long key) {
        return (int) HashCommon.mix(key >>> 20) & (COUNT - 1);
    }

    @SuppressWarnings("unchecked")
    static <V> LightSnapshot<V> seed(Long2ObjectOpenHashMap<V> source) {
        var pages = (Long2ObjectOpenHashMap<V>[]) new Long2ObjectOpenHashMap<?>[COUNT];
        var it = source.long2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            long key = entry.getLongKey();
            int i = index(key);
            if (pages[i] == null) pages[i] = new Long2ObjectOpenHashMap<>();
            pages[i].put(key, entry.getValue());
        }
        return new LightSnapshot<>(pages, source.size());
    }

    LightSnapshot<V> update(Long2ObjectOpenHashMap<V> source, LongSet dirty) {
        if (dirty.isEmpty()) return this;
        var next = pages.clone();
        int entries = size;
        var keys = dirty.iterator();
        while (keys.hasNext()) {
            long key = keys.nextLong();
            int i = index(key);
            var page = next[i];
            V value = source.get(key);
            boolean present = value != null || source.containsKey(key);
            boolean existed = page != null && page.containsKey(key);
            if (present == existed && (!present || page.get(key) == value)) continue;

            if (page == null) next[i] = page = new Long2ObjectOpenHashMap<>();
            else if (page == pages[i]) next[i] = page = page.clone();
            if (present) {
                page.put(key, value);
                if (!existed) entries++;
            } else {
                page.remove(key);
                if (page.isEmpty()) next[i] = null;
                entries--;
            }
        }
        return new LightSnapshot<>(next, entries);
    }

    boolean identical(Long2ObjectOpenHashMap<V> vanilla) {
        if (size != vanilla.size()) return false;
        var it = vanilla.long2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            var e = it.next();
            if (!containsKey(e.getLongKey()) || get(e.getLongKey()) != e.getValue()) return false;
        }
        return true;
    }

    @Override public V get(long key) {
        var page = pages[index(key)];
        return page == null ? null : page.get(key);
    }

    @Override public boolean containsKey(long key) {
        var page = pages[index(key)];
        return page != null && page.containsKey(key);
    }

    @Override public V getOrDefault(long key, V fallback) {
        var page = pages[index(key)];
        return page == null ? fallback : page.getOrDefault(key, fallback);
    }

    @Override public boolean containsValue(Object value) {
        for (var page : pages) if (page != null && page.containsValue(value)) return true;
        return false;
    }

    @Override public void forEach(LongObjectBiConsumer<? super V> action) {
        for (var page : pages) if (page != null) page.forEach(action);
    }

    // A copy of a visible snapshot must be an independent, writable vanilla map.
    @Override public Long2ObjectOpenHashMap<V> clone() {
        var result = new Long2ObjectOpenHashMap<V>(size);
        for (var page : pages) if (page != null) result.putAll(page);
        return result;
    }

    @Override public Long2ObjectMap.FastEntrySet<V> long2ObjectEntrySet() { return clone().long2ObjectEntrySet(); }
    @Override public LongSet keySet() { return clone().keySet(); }
    @Override public ObjectCollection<V> values() { return clone().values(); }
    @Override public int hashCode() {
        int hash = 0;
        for (var page : pages) if (page != null) hash += page.hashCode();
        return hash;
    }

    // No writer may use the inherited flat table or change a published page.
    private static UnsupportedOperationException frozen() {
        return new UnsupportedOperationException("Published light snapshot");
    }
    @Override public void defaultReturnValue(V value) { throw frozen(); }
    @Override public void ensureCapacity(int capacity) { throw frozen(); }
    @Override public void putAll(java.util.Map<? extends Long, ? extends V> map) { throw frozen(); }
    @Override public void replaceAll(BiFunction<? super Long, ? super V, ? extends V> fn) { throw frozen(); }
    @Override public void clear() { throw frozen(); }
    @Override public V put(long k, V v) { throw frozen(); }
    @Override public V putIfAbsent(long k, V v) { throw frozen(); }
    @Override public V remove(long k) { throw frozen(); }
    @Override public boolean remove(long k, Object v) { throw frozen(); }
    @Override public V replace(long k, V v) { throw frozen(); }
    @Override public boolean replace(long k, V old, V v) { throw frozen(); }
    @Override public V computeIfAbsent(long k, LongFunction<? extends V> fn) { throw frozen(); }
    @Override public V computeIfAbsent(long k, Long2ObjectFunction<? extends V> fn) { throw frozen(); }
    @Override public V computeIfPresent(long k, BiFunction<? super Long, ? super V, ? extends V> fn) { throw frozen(); }
    @Override public V compute(long k, BiFunction<? super Long, ? super V, ? extends V> fn) { throw frozen(); }
    @Override public V merge(long k, V v, BiFunction<? super V, ? super V, ? extends V> fn) { throw frozen(); }
}
