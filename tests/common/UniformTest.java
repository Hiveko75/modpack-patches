package io.github.hiveko.vanillafinest.fixes.voxy;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

public class UniformTest {
    public Object getUniforms() {
        return null;
    }

    @Test
    void snapshot() {
        String[] names = {"packOnly", null};
        MissingUniforms.setRequested(names);
        names[0] = "changed";
        try {
            assertTrue(MissingUniforms.patch(this, "x = packOnly;").contains("const float packOnly = 0.0;"));
            assertNull(MissingUniforms.patch(this, "x = changed;"));
            assertNull(MissingUniforms.patch(this, "float packOnly;"));
        } finally {
            MissingUniforms.setRequested(null);
        }
        assertNull(MissingUniforms.patch(this, "x = packOnly;"));
    }
}
