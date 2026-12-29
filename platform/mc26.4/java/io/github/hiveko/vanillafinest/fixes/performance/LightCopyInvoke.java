package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.ArrayList;
import java.util.Collection;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.spongepowered.asm.mixin.injection.points.BeforeInvoke;
import org.spongepowered.asm.mixin.injection.struct.InjectionPointData;

/** Leave vanilla copying intact if another transformer made the call site ambiguous. */
public final class LightCopyInvoke extends BeforeInvoke {
    public static final String ID = "io.github.hiveko.vanillafinest.fixes.performance.LightCopyInvoke";
    private final String expectedDescriptor;

    public LightCopyInvoke(InjectionPointData data) {
        super(data);
        // The typed copy returns its own map class. Skip the bridge and any added overloads.
        expectedDescriptor = data.get("typedCopy", false)
                ? "()L" + data.getMixin().getTargetClassRef() + ";" : "()V";
    }

    @Override public boolean find(String desc, InsnList insns, Collection<AbstractInsnNode> nodes) {
        if (!expectedDescriptor.equals(desc)) return false;
        var matches = new ArrayList<AbstractInsnNode>(2);
        super.find(desc, insns, matches);
        if (matches.size() != 1) return false;
        return nodes.add(matches.getFirst());
    }
}
