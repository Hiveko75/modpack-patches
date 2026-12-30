package io.github.hiveko.vanillafinest.fixes.performance;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;

/** Synthetic instruction lists for matching only. No Minecraft classes are loaded. */
class LayoutTest {
    @Test
    void rejectsChangedLoopAndBatchOperands() {
        LayoutRejections.check(() -> readiness(1), LoopGuards::readiness,
                8, 13, 18, 19, 22, 25, 30, 31, 32, 33, 36, 37, 38);
        LayoutRejections.check(LayoutTest::iris, IrisHooks::install, 0, 1, 2, 3, 4, 5);
    }

    @Test
    void rejectsWrongBatchFieldsAndHandlerSignature() {
        var node = iris();
        node.fields.getFirst().desc = "Ljava/lang/Object;";
        LayoutRejections.assertUnchanged(node, IrisHooks::install, "map");
        node = iris();
        node.fields.getLast().desc = "I";
        LayoutRejections.assertUnchanged(node, IrisHooks::install, "shadow flag");
        node = iris();
        ((MethodInsnNode) node.methods.getFirst().instructions.getLast()).desc = "()V";
        LayoutRejections.assertUnchanged(node, IrisHooks::install, "handler");
    }

    @Test
    void rejectsWrongGeometryMethodOrRedirectWithoutInstallingBarriers() {
        assertIrisRejected("geometry name", m -> m.name = "onIndexSegmentChange");
        assertIrisRejected("geometry signature", m -> m.desc = "()V");
        assertIrisRejected("vertex signature", m -> ((MethodInsnNode) m.instructions.getFirst()).desc = "()V");
        assertIrisRejected("redirect owner", m -> ((MethodInsnNode) m.instructions.getLast()).owner = "Other");
        assertIrisRejected("redirect opcode", m -> ((MethodInsnNode) m.instructions.getLast()).setOpcode(INVOKESTATIC));
    }

    private static void assertIrisRejected(String reason, java.util.function.Consumer<MethodNode> change) {
        var node = iris();
        var update = new MethodNode(0, "update", "()V", null, null);
        var original = new InsnNode(RETURN);
        update.instructions.add(original);
        node.methods.add(update);
        LayoutRejections.assertRejected(node, IrisHooks::install, reason, change);
        assertSame(original, update.instructions.getFirst(), reason);
        assertEquals(1, update.instructions.size(), reason);
    }

    @Test
    void rejectsStaticTruncatedOrRetargetedReadinessLoops() {
        LayoutRejections.assertRejected(readiness(1), LoopGuards::readiness, "static", m -> m.access = ACC_STATIC);
        LayoutRejections.assertRejected(readiness(1), LoopGuards::readiness, "truncated",
                m -> m.instructions.remove(m.instructions.getLast()));
        LayoutRejections.assertRejected(readiness(1), LoopGuards::readiness, "increment local",
                m -> ((IincInsnNode) LayoutRejections.instruction(m.instructions, 32)).var++);
    }

    private static ClassNode iris() {
        var node = new ClassNode();
        node.name = "Fixture";
        for (String name : new String[]{"cachedBatches", "regularCachedBatches", "shadowCachedBatches"}) {
            node.fields.add(new FieldNode(0, name, "Ljava/util/Map;", null, null));
        }
        node.fields.add(new FieldNode(0, "iris$shadowRenderListActive", "Z", null, null));
        var method = new MethodNode(0, "onGeometrySegmentChange", "(I)V", null, null);
        node.methods.add(method);
        var ops = method.instructions;
        ops.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "onVertexSegmentChanged", "(I)V", false));
        ops.add(new VarInsnNode(ALOAD, 0));
        ops.add(new VarInsnNode(ASTORE, 2));
        ops.add(new VarInsnNode(ALOAD, 0));
        ops.add(new VarInsnNode(ALOAD, 2));
        ops.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "handler$iris$clearAllBatchesAfterGeometryChange",
                "(LFixture;)V", false));
        return node;
    }

    @Test
    void irisKeepsOriginalCallAndRejectsChangedLayouts() {
        var valid = iris();
        var ops = valid.methods.getFirst().instructions;
        var clear = ops.getLast();
        assertTrue(IrisHooks.install(valid));
        assertInstanceOf(LabelNode.class, clear.getNext());
        assertEquals(5, valid.methods.getFirst().maxStack);

        var changed = iris();
        ops = changed.methods.getFirst().instructions;
        ((VarInsnNode) ops.get(4)).var = 3;
        var before = ops.toArray();
        assertFalse(IrisHooks.install(changed));
        assertArrayEquals(before, ops.toArray());

        var duplicate = iris();
        ops = duplicate.methods.getFirst().instructions;
        ops.add(ops.getLast().clone(null));
        assertFalse(IrisHooks.install(duplicate));
        assertEquals(7, ops.size());
    }

    private static ClassNode readiness(int increment) {
        var node = new ClassNode();
        var method = new MethodNode(0, "updateMerged", "(II)V", null, null);
        node.methods.add(method);
        var labels = new LabelNode[71];
        for (int i = 0; i < labels.length; i++) labels[i] = new LabelNode();
        for (int i = 0; i < labels.length; i++) {
            method.instructions.add(labels[i]);
            method.instructions.add(new InsnNode(NOP));
        }
        var ops = method.instructions;
        var original = ops.toArray();
        for (int site : new int[]{8, 31}) ops.set(original[2 * site + 1], new VarInsnNode(ISTORE, 5));
        ops.set(original[2 * 13 + 1], new JumpInsnNode(IF_ICMPGT, labels[36]));
        ops.set(original[2 * 18 + 1], new JumpInsnNode(IF_ICMPGT, labels[34]));
        for (int site : new int[]{19, 36}) ops.set(original[2 * site + 1], new VarInsnNode(ILOAD, 5));
        ops.set(original[2 * 22 + 1], new VarInsnNode(ILOAD, 6));
        ops.set(original[2 * 25 + 1], new VarInsnNode(ILOAD, 7));
        ops.set(original[2 * 30 + 1], new InsnNode(IAND));
        ops.set(original[2 * 32 + 1], new IincInsnNode(7, increment));
        ops.set(original[2 * 33 + 1], new JumpInsnNode(GOTO, labels[16]));
        ops.set(original[2 * 37 + 1], new InsnNode(ICONST_3));
        ops.set(original[2 * 38 + 1], new JumpInsnNode(IF_ICMPNE, labels[55]));
        return node;
    }

    @Test
    void readinessIgnoresLabelsButRequiresTheExactLoop() {
        var valid = readiness(1);
        assertTrue(LoopGuards.readiness(valid));
        assertEquals(152, valid.methods.getFirst().instructions.size());
        var invalid = readiness(2);
        var ops = invalid.methods.getFirst().instructions;
        var before = ops.toArray();
        assertFalse(LoopGuards.readiness(invalid));
        assertArrayEquals(before, ops.toArray());
    }
}
