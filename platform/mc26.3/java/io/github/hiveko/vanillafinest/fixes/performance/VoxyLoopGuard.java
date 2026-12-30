package io.github.hiveko.vanillafinest.fixes.performance;

import org.objectweb.asm.tree.*;

import static io.github.hiveko.vanillafinest.fixes.performance.LoopGuards.Code;
import static io.github.hiveko.vanillafinest.fixes.performance.LoopGuards.code;
import static org.objectweb.asm.Opcodes.*;

/** Only 26.3 has this Voxy probe. Keep the second pass intact. */
final class VoxyLoopGuard {
    private VoxyLoopGuard() {}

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
        c.method().instructions.insert(c.op(82), new JumpInsnNode(GOTO, c.target(39)));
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
}
