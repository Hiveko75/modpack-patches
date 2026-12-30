package io.github.hiveko.vanillafinest.fixes.performance;

import static org.junit.jupiter.api.Assertions.*;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashMap;
import org.junit.jupiter.api.Test;

class LightSnapshotTest {
    private static final long NEXT_COLUMN = 1L << 20;

    private static Long2ObjectOpenHashMap<String> source() {
        var map = new Long2ObjectOpenHashMap<String>();
        map.put(0L, "zero");
        map.put(NEXT_COLUMN - 1, "neighbor");
        map.put(NEXT_COLUMN, "other");
        map.put(-1L, null);
        return map;
    }

    private static void assertContents(Long2ObjectOpenHashMap<String> expected, LightSnapshot<String> actual) {
        assertEquals(expected, actual);
        assertEquals(actual, expected);
        assertEquals(expected.hashCode(), actual.hashCode());
        assertEquals(expected.keySet(), actual.keySet());
        assertEquals(expected.size(), actual.values().size());
        var visited = new HashMap<Long, String>();
        actual.forEach((long key, String value) -> {
            assertFalse(visited.containsKey(key));
            visited.put(key, value);
        });
        assertEquals(new HashMap<>(expected), visited);
        assertTrue(actual.identical(expected));
    }

    @Test
    void updatesPreserveEarlierGenerationsAcrossPages() {
        var map = source();
        var first = LightSnapshot.seed(map);
        assertSame(first, first.update(map, new LongOpenHashSet()));
        map.remove(0L);
        map.put(NEXT_COLUMN - 1, "replaced");
        map.put(2L, "added");
        var second = first.update(map, LongOpenHashSet.of(0L, NEXT_COLUMN - 1, 2L));
        var middle = map.clone();
        assertNotEquals(first, second);
        map.remove(NEXT_COLUMN);
        map.remove(-1L);
        var third = second.update(map, LongOpenHashSet.of(NEXT_COLUMN, -1L));
        assertContents(source(), first);
        assertContents(middle, second);
        assertContents(map, third);
        assertNull(second.getOrDefault(-1L, "missing"));
        assertEquals("missing", third.getOrDefault(-1L, "missing"));
        assertTrue(second.containsValue(null));
        assertFalse(third.containsValue(null));
    }

    @Test
    void writableCopiesAndDetachedViewsCannotChangePublishedPages() {
        var map = source();
        var snapshot = LightSnapshot.seed(map);
        var copy = snapshot.clone();
        assertEquals(map, copy);
        copy.remove(0L);
        copy.put(NEXT_COLUMN, "changed");
        copy.put(3L, "new");
        snapshot.keySet().remove(NEXT_COLUMN);
        snapshot.values().clear();
        snapshot.long2ObjectEntrySet().clear();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.put(1L, "new"));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.remove(0L));
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertContents(map, snapshot);
        assertEquals(map, snapshot.clone());
    }

    @Test
    void equalValuesWithDifferentIdentityStillReplaceTheReference() {
        var map = new Long2ObjectOpenHashMap<java.util.List<String>>();
        var before = new java.util.ArrayList<String>();
        var after = new java.util.ArrayList<String>();
        map.put(0L, before);
        var first = LightSnapshot.seed(map);
        map.put(0L, after);
        var second = first.update(map, LongOpenHashSet.of(0L));
        assertEquals(first, second);
        assertFalse(first.identical(map));
        assertSame(before, first.get(0L));
        assertSame(after, second.get(0L));
    }

    @Test
    void removingTheLastEntryAndRepopulatingDoesNotReviveOldValues() {
        var map = new Long2ObjectOpenHashMap<String>();
        map.put(0L, "old");
        var first = LightSnapshot.seed(map);
        map.clear();
        var empty = first.update(map, LongOpenHashSet.of(0L, 1L));
        assertContents(map, empty);
        map.put(1L, "replacement");
        var next = empty.update(map, LongOpenHashSet.of(1L));
        assertContents(map, next);
        assertFalse(next.containsKey(0L));
        assertTrue(empty.isEmpty());
        assertEquals("old", first.get(0L));
    }
}
