package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.function.Predicate;
import java.util.function.Supplier;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.NOP;

final class LayoutRejections {
    private LayoutRejections() {}

    static void check(Supplier<ClassNode> fixture, Predicate<ClassNode> install, int... sites) {
        for (int site : sites) {
            var node = fixture.get();
            var ops = node.methods.getFirst().instructions;
            var target = instruction(ops, site);
            if (target instanceof JumpInsnNode jump) {
                var wrong = new LabelNode();
                ops.insert(wrong);
                var original = jump.label;
                jump.label = wrong;
                unchanged(node, install, "redirect at " + site);
                jump.label = original;
                ops.remove(wrong);
            }
            ops.set(target, new InsnNode(NOP));
            unchanged(node, install, "missing instruction at " + site);
        }
    }

    private static AbstractInsnNode instruction(InsnList ops, int site) {
        int index = 0;
        for (var op : ops) {
            if (op.getOpcode() >= 0 && index++ == site) return op;
        }
        throw new AssertionError("Missing fixture instruction " + site);
    }

    static void unchanged(ClassNode node, Predicate<ClassNode> install, String reason) {
        var method = node.methods.getFirst();
        var before = method.instructions.toArray();
        int stack = method.maxStack;
        int locals = method.maxLocals;
        assertFalse(install.test(node), reason);
        assertArrayEquals(before, method.instructions.toArray(), reason);
        assertEquals(stack, method.maxStack, reason);
        assertEquals(locals, method.maxLocals, reason);
    }
}
