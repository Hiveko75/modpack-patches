package io.github.hiveko.vanillafinest.fixes.performance;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;
import static io.github.hiveko.vanillafinest.fixes.performance.LayoutRejections.instruction;

/** Only 26.3 has the Voxy light probe. Match offsets without executing the synthetic method. */
class VoxyLayoutTest {
    @Test
    void requiresExactLightEngineAndSectionTypeForBothLayers() {
        LayoutRejections.assertRejected(probe(4), VoxyLoopGuard::voxy, "wrong overload", m -> m.desc = "()Z");
        for (int site : new int[]{71, 77}) {
            assertLightRejected(site, "call opcode", call -> call.setOpcode(INVOKESTATIC));
            assertLightRejected(site, "call owner", call -> call.owner = "OtherEngine");
            assertLightRejected(site, "call name", call -> call.name = "getSectionType");
            assertFieldRejected(site + 1, "field opcode", field -> field.setOpcode(GETFIELD));
            assertFieldRejected(site + 1, "field owner", field -> field.owner = "OtherType");
            assertFieldRejected(site + 1, "field name", field -> field.name = "LIGHT_ONLY");
        }
    }

    private static void assertLightRejected(int site, String reason, java.util.function.Consumer<MethodInsnNode> change) {
        LayoutRejections.assertRejected(probe(4), VoxyLoopGuard::voxy, reason + " at " + site,
                m -> change.accept((MethodInsnNode) instruction(m.instructions, site)));
    }

    private static void assertFieldRejected(int site, String reason, java.util.function.Consumer<FieldInsnNode> change) {
        LayoutRejections.assertRejected(probe(4), VoxyLoopGuard::voxy, reason + " at " + site,
                m -> change.accept((FieldInsnNode) instruction(m.instructions, site)));
    }

    @Test
    void rejectsChangedLightTestsAndLoopExits() {
        LayoutRejections.check(() -> probe(4), VoxyLoopGuard::voxy,
                21, 39, 62, 71, 72, 73, 77, 78, 79, 80, 81, 82, 84, 85, 86, 87, 88, 164, 165);
    }

    private static ClassNode probe(int exitSlot) {
        var node = new ClassNode();
        var method = new MethodNode(0, "enqueueIngest",
                "(Lme/cortex/voxy/common/world/WorldEngine;Lnet/minecraft/world/level/chunk/LevelChunk;)Z", null, null);
        node.methods.add(method);
        var labels = new LabelNode[276];
        for (int i = 0; i < labels.length; i++) labels[i] = new LabelNode();
        var ops = method.instructions;
        for (int i = 0; i < labels.length; i++) {
            ops.add(labels[i]);
            ops.add(new InsnNode(NOP));
        }
        var original = ops.toArray();
        ops.set(original[2 * 21 + 1], new VarInsnNode(ISTORE, 4));
        ops.set(original[2 * 39 + 1], new JumpInsnNode(IF_ICMPGE, labels[85]));
        ops.set(original[2 * 62 + 1], new VarInsnNode(ISTORE, 6));
        for (int site : new int[]{71, 77}) {
            ops.set(original[2 * site + 1], new MethodInsnNode(INVOKEVIRTUAL,
                    "net/minecraft/world/level/lighting/LevelLightEngine", "getDebugSectionType", "()V", false));
            ops.set(original[2 * site + 3], new FieldInsnNode(GETSTATIC,
                    "net/minecraft/world/level/lighting/LayerLightSectionStorage$SectionType", "LIGHT_AND_DATA", "I"));
            ops.set(original[2 * site + 5], new JumpInsnNode(IF_ACMPEQ, labels[81]));
        }
        ops.set(original[2 * 80 + 1], new JumpInsnNode(GOTO, labels[83]));
        ops.set(original[2 * 81 + 1], new InsnNode(ICONST_1));
        ops.set(original[2 * 82 + 1], new VarInsnNode(ISTORE, 4));
        ops.set(original[2 * 84 + 1], new JumpInsnNode(GOTO, labels[37]));
        ops.set(original[2 * 85 + 1], new VarInsnNode(ILOAD, 6));
        ops.set(original[2 * 86 + 1], new JumpInsnNode(IFEQ, labels[164]));
        ops.set(original[2 * 87 + 1], new VarInsnNode(ILOAD, 4));
        ops.set(original[2 * 88 + 1], new JumpInsnNode(IFNE, labels[164]));
        ops.set(original[2 * 164 + 1], new VarInsnNode(ILOAD, exitSlot));
        ops.set(original[2 * 165 + 1], new JumpInsnNode(IFNE, labels[168]));
        return node;
    }

    @Test
    void shortcutRetainsTheSecondPass() {
        var valid = probe(4);
        var ops = valid.methods.getFirst().instructions;
        var store = ops.get(2 * 82 + 1);
        var exit = ops.get(2 * 85);
        assertTrue(VoxyLoopGuard.voxy(valid));
        var shortcut = assertInstanceOf(JumpInsnNode.class, store.getNext());
        assertEquals(GOTO, shortcut.getOpcode());
        assertSame(exit, shortcut.label);

        var changed = probe(5);
        var untouched = changed.methods.getFirst().instructions;
        var before = untouched.toArray();
        assertFalse(VoxyLoopGuard.voxy(changed));
        assertArrayEquals(before, untouched.toArray());
    }
}
