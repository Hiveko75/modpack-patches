package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.tree.*;

import static org.objectweb.asm.Opcodes.*;

/**
 * Add only short branches to the verified loops. Keep upstream queue handling,
 * section copying and interval maintenance in place. Validate the transformed
 * instruction sites as well as the original jar fingerprints. Offsets below
 * count executable instructions only, excluding labels, frames and debug info.
 */
final class LoopGuards {
    private LoopGuards() {}

    private record Code(MethodNode method, List<AbstractInsnNode> ops) {
        AbstractInsnNode op(int i) { return ops.get(i); }

        boolean local(int i, int opcode, int slot) {
            return op(i) instanceof VarInsnNode v && v.getOpcode() == opcode && v.var == slot;
        }

        boolean jump(int i, int opcode, int to) {
            if (!(op(i) instanceof JumpInsnNode j) || j.getOpcode() != opcode) return false;
            AbstractInsnNode at = j.label;
            while (at != null && at.getOpcode() < 0) at = at.getNext();
            return at == op(to);
        }

        LabelNode target(int i) { return ((JumpInsnNode) op(i)).label; }
    }

    private static Code code(ClassNode target, String name, String desc, int count) {
        for (MethodNode m : target.methods) {
            if (!name.equals(m.name) || !desc.equals(m.desc) || (m.access & ACC_STATIC) != 0) continue;
            List<AbstractInsnNode> ops = new ArrayList<>();
            for (var insn : m.instructions) if (insn.getOpcode() >= 0) ops.add(insn);
            if (ops.size() == count) return new Code(m, ops);
        }
        return null;
    }

    static boolean voxy(ClassNode target) {
        var c = code(target, "enqueueIngest",
                "(Lme/cortex/voxy/common/world/WorldEngine;Lnet/minecraft/world/level/chunk/LevelChunk;)Z", 276);
        if (c == null || !c.local(21, ISTORE, 4) || !c.jump(39, IF_ICMPGE, 85)
                || !c.local(62, ISTORE, 6)
                || !lightTest(c, 71) || !lightTest(c, 77)
                || !c.jump(80, GOTO, 83) || c.op(81).getOpcode() != ICONST_1
                || !c.local(82, ISTORE, 4) || !c.jump(84, GOTO, 37)
                || invalidLightExit(c)) return false;

        // Both light layers set the same flag. Once true, the all-air result
        // is immaterial. Exit only the probe, before the original second pass.
        c.method.instructions.insert(c.op(82), new JumpInsnNode(GOTO, c.target(39)));
        return true;
    }

    private static boolean invalidLightExit(Code c) {
        return !c.local(85, ILOAD, 6) || !c.jump(86, IFEQ, 164)
                || !c.local(87, ILOAD, 4) || !c.jump(88, IFNE, 164)
                || !c.local(164, ILOAD, 4) || !c.jump(165, IFNE, 168);
    }

    private static boolean lightTest(Code c, int i) {
        return c.op(i) instanceof MethodInsnNode m && m.getOpcode() == INVOKEVIRTUAL
                && m.owner.equals("net/minecraft/world/level/lighting/LevelLightEngine")
                && m.name.equals("getDebugSectionType")
                && c.op(i + 1) instanceof FieldInsnNode f && f.getOpcode() == GETSTATIC
                && f.owner.equals("net/minecraft/world/level/lighting/LayerLightSectionStorage$SectionType")
                && f.name.equals("LIGHT_AND_DATA")
                && c.jump(i + 2, IF_ACMPEQ, 81);
    }

    static boolean readiness(ClassNode target) {
        var c = code(target, "updateMerged", "(II)V", 71);
        if (c == null || invalidReadinessLoop(c)
                || !(c.op(32) instanceof IincInsnNode inc) || inc.var != 7 || inc.incr != 1
                || !c.jump(33, GOTO, 16) || !c.local(36, ILOAD, 5)
                || c.op(37).getOpcode() != ICONST_3 || !c.jump(38, IF_ICMPNE, 55)) return false;

        // Flags combine by AND. Once either block data or light is missing,
        // take the existing exit to Sodium's normal ready/unready decision.
        var next = new LabelNode();
        var guard = new InsnList();
        guard.add(new VarInsnNode(ILOAD, 5));
        guard.add(new InsnNode(ICONST_3));
        guard.add(new InsnNode(IAND));
        guard.add(new InsnNode(ICONST_3));
        guard.add(new JumpInsnNode(IF_ICMPNE, c.target(13)));
        // The centre was already read before the two loops.
        guard.add(new VarInsnNode(ILOAD, 6));
        guard.add(new VarInsnNode(ILOAD, 7));
        guard.add(new InsnNode(IOR));
        guard.add(new JumpInsnNode(IFEQ, next));
        c.method.instructions.insertBefore(c.op(32), next);
        c.method.instructions.insertBefore(c.op(19), guard);
        return true;
    }

    private static boolean invalidReadinessLoop(Code c) {
        return !c.local(8, ISTORE, 5)
                || !c.jump(13, IF_ICMPGT, 36) || !c.jump(18, IF_ICMPGT, 34)
                || !c.local(19, ILOAD, 5) || !c.local(22, ILOAD, 6) || !c.local(25, ILOAD, 7)
                || c.op(30).getOpcode() != IAND || !c.local(31, ISTORE, 5);
    }
}
