package io.github.hiveko.vanillafinest.fixes.performance;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

import static org.junit.jupiter.api.Assertions.*;

class PerformanceSelectionTest {
    private static final String PREFIX = "io.github.hiveko.vanillafinest.fixes.mixin.performance.";

    @Test
    void selectionStaysLocalToThePlugin() {
        var first = new PerformancePlugin();
        var second = new PerformancePlugin();
        first.add(true, "ChunkTrackerMixin", "NativeBufferMixin");
        first.add(false, "OtherMixin");
        assertTrue(first.shouldApplyMixin("target", PREFIX + "NativeBufferMixin"));
        assertTrue(first.shouldApplyMixin("target", PREFIX + "ChunkTrackerMixin"));
        assertFalse(first.shouldApplyMixin("target", PREFIX + "OtherMixin"));
        assertFalse(second.shouldApplyMixin("target", PREFIX + "NativeBufferMixin"));
        assertTrue(first.shouldApplyMixin("target", "example.mixin.unrelated.Other"));
    }

    @Test
    void onlyRecognizedLayoutHooksInspectInstructions() {
        var plugin = new PerformancePlugin();
        var empty = new ClassNode();
        assertFalse(plugin.applyLayout("ChunkTrackerMixin", empty));
        assertFalse(plugin.applyLayout("IrisGeometryMixin", empty));
        assertTrue(plugin.applyLayout("NativeBufferMixin", empty));
    }
}
