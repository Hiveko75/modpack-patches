package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.tree.*;

import static org.objectweb.asm.Opcodes.*;

/** Only used by PerformancePlugin on pinned classes. Refuse unexpected transformed sites. */
final class FlightHooks {
    private static final String OWN = "io/github/hiveko/vanillafinest/fixes/performance/";
    private static final String LIST = "net/minecraft/core/NonNullList";
    private FlightHooks() {}

    private static MethodNode find(ClassNode node, String name, String desc) {
        for (var m : node.methods) if (name.equals(m.name) && desc.equals(m.desc)) return m;
        return null;
    }

    private static List<AbstractInsnNode> code(MethodNode m) {
        var ops = new ArrayList<AbstractInsnNode>();
        if (m != null) for (var op : m.instructions) if (op.getOpcode() >= 0) ops.add(op);
        return ops;
    }

    private static boolean local(AbstractInsnNode op, int opcode, int slot) {
        return op instanceof VarInsnNode v && v.getOpcode() == opcode && v.var == slot;
    }

    private static boolean call(AbstractInsnNode op, String owner, String name, String desc) {
        return op instanceof MethodInsnNode m && owner.equals(m.owner)
                && name.equals(m.name) && desc.equals(m.desc);
    }

    private static MethodInsnNode hook(String owner, String name, String desc) {
        return new MethodInsnNode(INVOKESTATIC, OWN + owner, name, desc, false);
    }

    private static AbstractInsnNode destination(JumpInsnNode jump) {
        AbstractInsnNode op = jump.label;
        while (op != null && op.getOpcode() < 0) op = op.getNext();
        return op;
    }

    static boolean slots(ClassNode node, String kind, int size) {
        String entity = "net/minecraft/world/level/block/entity/" + kind + "BlockEntity";
        var method = find(node, "extract" + kind + "State", "(L" + entity
                + ";Lnet/minecraft/client/renderer/state/level/CameraRenderState;F"
                + "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z)"
                + "Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;");
        var ops = code(method);
        if (ops.size() != 25 || (method.access & ACC_STATIC) == 0
                || invalidIterator(ops, entity)
                || !(ops.get(6) instanceof JumpInsnNode empty) || empty.getOpcode() != IFEQ
                || destination(empty) != ops.get(23) || invalidStackCheck(ops)
                || invalidDispatch(ops)) return false;

        // Reuse the original dispatcher and null return. Slot 5 is unused until the iterator store.
        var occupied = new LabelNode();
        var original = new LabelNode();
        var scan = new InsnList();
        scan.add(new VarInsnNode(ASTORE, 5));
        scan.add(new VarInsnNode(ALOAD, 5));
        scan.add(new InsnNode(ICONST_0 + size));
        scan.add(hook("SlotScan", "inspect", "(L" + LIST + ";I)I"));
        scan.add(new InsnNode(DUP));
        scan.add(new JumpInsnNode(IFLT, original));
        scan.add(new JumpInsnNode(IFNE, occupied));
        scan.add(new JumpInsnNode(GOTO, empty.label));
        scan.add(original);
        scan.add(new InsnNode(POP));
        scan.add(new VarInsnNode(ALOAD, 5));
        method.instructions.insertBefore(ops.get(14), occupied);
        method.instructions.insertBefore(ops.get(2), scan);
        return true;
    }

    private static boolean invalidIterator(List<AbstractInsnNode> ops, String entity) {
        return !local(ops.get(0), ALOAD, 0) || !call(ops.get(1), entity, "getItems", "()L" + LIST + ";")
                || !call(ops.get(2), LIST, "iterator", "()Ljava/util/Iterator;")
                || !local(ops.get(3), ASTORE, 5) || !local(ops.get(4), ALOAD, 5)
                || !call(ops.get(5), "java/util/Iterator", "hasNext", "()Z");
    }

    private static boolean invalidStackCheck(List<AbstractInsnNode> ops) {
        return !local(ops.get(7), ALOAD, 5)
                || !call(ops.get(8), "java/util/Iterator", "next", "()Ljava/lang/Object;")
                || !(ops.get(12) instanceof FieldInsnNode f) || !f.name.equals("EMPTY")
                || !f.owner.equals("net/minecraft/world/item/ItemStack");
    }

    private static boolean invalidDispatch(List<AbstractInsnNode> ops) {
        return !(ops.get(13) instanceof JumpInsnNode skip) || skip.getOpcode() != IF_ACMPEQ
                || destination(skip) != ops.get(22) || ops.get(14).getOpcode() != INVOKESTATIC
                || !(ops.get(20) instanceof MethodInsnNode dispatch) || !dispatch.name.equals("tryExtractRenderState")
                || ops.get(21).getOpcode() != ARETURN || ops.get(23).getOpcode() != ACONST_NULL
                || ops.get(24).getOpcode() != ARETURN;
    }
}
