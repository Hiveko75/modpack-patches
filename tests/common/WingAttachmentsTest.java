package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import static org.junit.jupiter.api.Assertions.*;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WingAttachmentsTest {
    private record Key(int id) {}

    private static class BaseState {
        Map<Key, Object> values;
    }

    private static final class State extends BaseState {
        private Map<Key, Object> identities;
    }

    private static final class NoTables {
        static final Map<Key, Object> SHARED = Map.of();
        final int revision = 1;
    }

    private static final class FixedTable {
        final Map<Key, Object> values = new HashMap<>();
    }

    @Test
    void noInstanceTablesIsSafeButAFinalTableDisablesReuse() {
        var plain = new NoTables();
        assertTrue(new WingAttachments<>(NoTables.class).detachFrom(plain));
        assertEquals(1, plain.revision);
        assertTrue(NoTables.SHARED.isEmpty());

        var fixed = new FixedTable();
        var original = fixed.values;
        assertFalse(new WingAttachments<>(FixedTable.class).detachFrom(fixed));
        assertSame(original, fixed.values);
    }

    @Test
    void nullTablesAreSkippedAndUnsupportedMapImplementationsFailClosed() {
        var layout = new WingAttachments<>(State.class);
        var copy = new State();
        assertTrue(layout.detachFrom(copy));
        assertNull(copy.identities);
        assertNull(copy.values);

        var unsupported = new LinkedHashMap<Key, Object>();
        copy.values = unsupported;
        assertFalse(layout.detachFrom(copy));
        assertSame(unsupported, copy.values);
    }

    @Test
    void rejectingAnInheritedTableAfterDetachingTheChildLeavesTheOriginalIntact() {
        var original = new State();
        var child = new HashMap<Key, Object>();
        var inherited = new LinkedHashMap<Key, Object>();
        var key = new Key(1);
        child.put(key, "child");
        inherited.put(key, "parent");
        original.identities = child;
        original.values = inherited;
        var copy = new State();
        copy.identities = original.identities;
        copy.values = original.values;

        assertFalse(new WingAttachments<>(State.class).detachFrom(copy));
        assertNotSame(child, copy.identities);
        assertSame(inherited, copy.values);
        copy.identities.clear();
        assertSame(child, original.identities);
        assertSame(inherited, original.values);
        assertEquals(Map.of(key, "child"), original.identities);
        assertEquals(Map.of(key, "parent"), original.values);
    }

    @Test
    void inheritedAndPrivateTablesKeepDistinctKeySemanticsAndIndependentStorage() {
        var key = new Key(1);
        var equalKey = new Key(1);
        var first = new Object();
        var second = new Object();
        var values = new HashMap<Key, Object>();
        values.put(key, first);
        var identities = new Reference2ObjectOpenHashMap<Key, Object>();
        identities.put(key, first);
        identities.put(equalKey, second);
        var copy = new State();
        copy.values = values;
        copy.identities = identities;

        assertTrue(new WingAttachments<>(State.class).detachFrom(copy));
        assertNotSame(values, copy.values);
        assertNotSame(identities, copy.identities);
        assertSame(first, copy.values.get(equalKey));
        assertSame(first, copy.identities.get(key));
        assertSame(second, copy.identities.get(equalKey));
        assertNull(copy.identities.get(new Key(1)));

        copy.values.clear();
        copy.identities.remove(key);
        assertSame(first, values.get(key));
        assertSame(first, identities.get(key));
        identities.clear();
        assertSame(second, copy.identities.get(equalKey));
    }
}
