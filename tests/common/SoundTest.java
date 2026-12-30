package io.github.hiveko.vanillafinest.fixes.esm;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class SoundTest {
    @Test
    void sameCountAndReplacedCache() {
        var list = new HashSet<String>();
        assertEquals(0, PackSounds.merge(List.of("a"), list, "registered"::equals));
        list.add("base");
        for (String sound : List.of("a", "b")) {
            assertEquals(1, PackSounds.merge(List.of(sound, "registered"), list, "registered"::equals));
        }
        assertEquals(Set.of("base", "a", "b"), list);
        assertEquals(0, PackSounds.merge(List.of("b"), list, "registered"::equals));
        var replacement = new HashSet<>(Set.of("base"));
        assertEquals(1, PackSounds.merge(List.of("b"), replacement, "registered"::equals));
        assertEquals(Set.of("base", "b"), replacement);
    }
}
