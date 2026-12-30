package io.github.hiveko.vanillafinest.fixes.performance;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LightTest {
    @ParameterizedTest
    @CsvSource({"BLOCK,true", "BLOCK,false", "SKY,true", "SKY,false"})
    void writableCopy(String layer, boolean verify) {
        var pages = new LightPages<String>(layer, verify);
        var source = new Long2ObjectOpenHashMap<String>();
        source.put(1L, "old");
        pages.prepare();
        var first = pages.snapshot(source);
        pages.finish();
        assertEquals(!verify, first instanceof LightSnapshot<?>);
        source.put(1L, "new");
        pages.changed(1L);
        pages.prepare();
        var next = pages.snapshot(source);
        pages.finish();
        assertEquals(!verify, next instanceof LightSnapshot<?>);
        var writable = next.clone();
        writable.put(1L, "other");
        assertEquals("old", first.get(1L));
        assertEquals("new", next.get(1L));
        assertEquals("other", writable.get(1L));
    }

    @Test
    void loaderApi() throws ReflectiveOperationException {
        var supported = PerformancePlugin.class.getDeclaredMethod("supportsLightCopyPoint");
        supported.setAccessible(true);
        assertEquals(Boolean.TRUE, supported.invoke(null));
    }
}
