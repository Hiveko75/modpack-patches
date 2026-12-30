package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;

final class LayoutRejections {
    private LayoutRejections() {}

    static void check(Supplier<ClassNode> fixture, Predicate<ClassNode> install, int... sites) {
        for (int site : sites) {
            var node = fixture.get();
            var ops = node.methods.getFirst().instructions;
            var target = instruction(ops, site);
            if (target instanceof VarInsnNode local) {
                local.var++;
                assertUnchanged(node, install, "different local at " + site);
                local.var--;
                local.setOpcode(local.getOpcode() == ALOAD ? ILOAD : ALOAD);
                assertUnchanged(node, install, "different local opcode at " + site);
            } else if (target instanceof JumpInsnNode jump) {
                var wrong = new LabelNode();
                ops.insert(wrong);
                var original = jump.label;
                jump.label = wrong;
                assertUnchanged(node, install, "redirect at " + site);
                jump.label = original;
                ops.remove(wrong);
                jump.setOpcode(jump.getOpcode() == IFEQ ? IFNE : IFEQ);
                assertUnchanged(node, install, "different jump opcode at " + site);
            }
            ops.set(target, new InsnNode(NOP));
            assertUnchanged(node, install, "missing instruction at " + site);
        }
    }

    static AbstractInsnNode instruction(InsnList ops, int site) {
        int index = 0;
        for (var op : ops) {
            if (op.getOpcode() >= 0 && index++ == site) return op;
        }
        throw new AssertionError("Missing fixture instruction " + site);
    }

    static void assertRejected(ClassNode node, Predicate<ClassNode> install, String reason, Consumer<MethodNode> change) {
        change.accept(node.methods.getFirst());
        assertUnchanged(node, install, reason);
    }

    static void assertUnchanged(ClassNode node, Predicate<ClassNode> install, String reason) {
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
