package io.github.hiveko.vanillafinest.fixes.performance;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;
import static io.github.hiveko.vanillafinest.fixes.performance.LayoutRejections.instruction;

/** Match the instruction shape only. Never load a game renderer or execute the synthetic method. */
class SlotLayoutTest {
    @Test
    void rejectsWrongMethodShapeAndStackConstants() {
        for (String kind : new String[]{"Shelf", "Campfire"}) {
            assertSlotsRejected(kind, "instance method", m -> m.access = 0);
            assertSlotsRejected(kind, "wrong signature", m -> m.desc = "()V");
            assertSlotsRejected(kind, "extra instruction", m -> m.instructions.add(new InsnNode(NOP)));
            assertSlotsRejected(kind, "items owner",
                    m -> ((MethodInsnNode) instruction(m.instructions, 1)).owner = "OtherEntity");
            assertSlotsRejected(kind, "iterator signature",
                    m -> ((MethodInsnNode) instruction(m.instructions, 2)).desc = "()Ljava/lang/Object;");
            assertSlotsRejected(kind, "stack owner",
                    m -> ((FieldInsnNode) instruction(m.instructions, 12)).owner = "OtherStack");
            assertSlotsRejected(kind, "stack constant",
                    m -> ((FieldInsnNode) instruction(m.instructions, 12)).name = "DEFAULT");
        }
    }

    private static void assertSlotsRejected(String kind, String reason, java.util.function.Consumer<MethodNode> change) {
        int size = kind.equals("Shelf") ? 3 : 4;
        LayoutRejections.assertRejected(layout(kind), node -> FlightHooks.slots(node, kind, size), kind + " " + reason, change);
    }

    @Test
    void rejectsChangedIteratorBranchesStackCheckAndDispatch() {
        LayoutRejections.check(() -> layout("Shelf"), node -> FlightHooks.slots(node, "Shelf", 3),
                0, 1, 2, 3, 4, 5, 6, 7, 8, 12, 13, 14, 20, 21, 23, 24);
    }

    private static ClassNode layout(String kind) {
        String entity = "net/minecraft/world/level/block/entity/" + kind + "BlockEntity";
        String list = "net/minecraft/core/NonNullList";
        String iterator = "java/util/Iterator";
        String item = "net/minecraft/world/item/ItemStack";
        var node = new ClassNode();
        var method = new MethodNode(ACC_STATIC, "extract" + kind + "State", "(L" + entity
                + ";Lnet/minecraft/client/renderer/state/level/CameraRenderState;F"
                + "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z)"
                + "Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;", null, null);
        node.methods.add(method);
        var ops = method.instructions;
        var loop = new LabelNode();
        var next = new LabelNode();
        var empty = new LabelNode();
        ops.add(new VarInsnNode(ALOAD, 0));
        ops.add(new MethodInsnNode(INVOKEVIRTUAL, entity, "getItems", "()L" + list + ";"));
        ops.add(new MethodInsnNode(INVOKEVIRTUAL, list, "iterator", "()Ljava/util/Iterator;"));
        ops.add(new VarInsnNode(ASTORE, 5));
        ops.add(loop);
        ops.add(new VarInsnNode(ALOAD, 5));
        ops.add(new MethodInsnNode(INVOKEINTERFACE, iterator, "hasNext", "()Z"));
        ops.add(new JumpInsnNode(IFEQ, empty));
        ops.add(new VarInsnNode(ALOAD, 5));
        ops.add(new MethodInsnNode(INVOKEINTERFACE, iterator, "next", "()Ljava/lang/Object;"));
        ops.add(new TypeInsnNode(CHECKCAST, item));
        ops.add(new VarInsnNode(ASTORE, 6));
        ops.add(new VarInsnNode(ALOAD, 6));
        ops.add(new FieldInsnNode(GETSTATIC, item, "EMPTY", "L" + item + ";"));
        ops.add(new JumpInsnNode(IF_ACMPEQ, next));
        ops.add(new MethodInsnNode(INVOKESTATIC, "Fixture", "dispatcher", "()LFixture;"));
        for (int i = 0; i < 5; i++) ops.add(new InsnNode(NOP));
        ops.add(new MethodInsnNode(INVOKEVIRTUAL, "Fixture", "tryExtractRenderState", "()Ljava/lang/Object;"));
        ops.add(new InsnNode(ARETURN));
        ops.add(next);
        ops.add(new JumpInsnNode(GOTO, loop));
        ops.add(empty);
        ops.add(new InsnNode(ACONST_NULL));
        ops.add(new InsnNode(ARETURN));
        return node;
    }

    @Test
    void guardedScanKeepsTheIteratorFallbackAndUsesTheRightSize() {
        for (String kind : new String[]{"Shelf", "Campfire"}) {
            var node = layout(kind);
            var ops = node.methods.getFirst().instructions;
            var iterator = ops.get(2);
            assertTrue(new PerformancePlugin().applyLayout(kind + "SlotsMixin", node));
            var call = assertInstanceOf(MethodInsnNode.class, ops.get(5));
            assertEquals("inspect", call.name);
            assertEquals(kind.equals("Shelf") ? ICONST_3 : ICONST_4, call.getPrevious().getOpcode());
            var fallback = assertInstanceOf(JumpInsnNode.class, ops.get(7));
            assertEquals(IFLT, fallback.getOpcode());
            assertEquals(POP, fallback.label.getNext().getOpcode());
            assertSame(iterator, fallback.label.getNext().getNext().getNext());
            assertFalse(FlightHooks.slots(node, kind, 3));
        }
    }

    @Test
    void mismatchedShapeLeavesOriginalInstructionsUntouched() {
        for (String name : new String[]{"iterator", "hasNext", "next", "tryExtractRenderState"}) {
            var node = layout("Shelf");
            var ops = node.methods.getFirst().instructions;
            for (var op : ops) {
                if (op instanceof MethodInsnNode call && call.name.equals(name)) call.name = "changed";
            }
            var before = ops.toArray();
            assertFalse(FlightHooks.slots(node, "Shelf", 3), name);
            assertArrayEquals(before, ops.toArray());
        }
    }
}
