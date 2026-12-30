package io.github.hiveko.vanillafinest.fixes.performance;

import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Run after Iris has redirected the cache clear. Do not cancel the method or
 * replace Iris's redirect. A changed layout leaves all original calls intact. */
final class IrisHooks {
    private static final String GUARD = "io/github/hiveko/vanillafinest/fixes/performance/IrisBatchGuard";
    static boolean install(ClassNode node) {
        String[] maps = {"cachedBatches","regularCachedBatches","shadowCachedBatches"};
        if (!hasBatchFields(node, maps)) return false;
        MethodNode m = node.methods.stream().filter(x -> x.name.equals("onGeometrySegmentChange") && x.desc.equals("(I)V")).findFirst().orElse(null);
        if (m == null) return false;
        MethodInsnNode call = findClearCall(node, m);
        VarInsnNode receiver = clearReceiver(call);
        if (receiver == null) return false;
        var check = new InsnList();
        check.add(new VarInsnNode(ALOAD,0));
        for (String name : maps) {
            check.add(new VarInsnNode(ALOAD,0));
            check.add(new FieldInsnNode(GETFIELD,node.name,name,"Ljava/util/Map;"));
        }
        check.add(new VarInsnNode(ALOAD,0));
        check.add(new FieldInsnNode(GETFIELD,node.name,"iris$shadowRenderListActive","Z"));
        check.add(new MethodInsnNode(INVOKESTATIC,GUARD,"skip","(Ljava/lang/Object;Ljava/util/Map;Ljava/util/Map;Ljava/util/Map;Z)Z",false));
        var after = new LabelNode();
        check.add(new JumpInsnNode(IFNE,after));
        m.instructions.insertBefore(receiver,check);
        m.instructions.insert(call,after);
        m.maxStack = Math.max(5,m.maxStack);
        installBarriers(node);
        return true;
    }

    private static VarInsnNode clearReceiver(MethodInsnNode call) {
        if (call == null || !(call.getPrevious() instanceof VarInsnNode arg) || arg.getOpcode()!=ALOAD ||
                !(arg.getPrevious() instanceof VarInsnNode receiver) || receiver.getOpcode()!=ALOAD || receiver.var!=0 ||
                !(receiver.getPrevious() instanceof VarInsnNode store) || store.getOpcode()!=ASTORE || store.var!=arg.var ||
                !(store.getPrevious() instanceof VarInsnNode self) || self.getOpcode()!=ALOAD || self.var!=0) return null;
        return receiver;
    }

    private static boolean hasBatchFields(ClassNode node, String[] maps) {
        for (String name : maps) {
            if (node.fields.stream().noneMatch(f -> f.name.equals(name) && f.desc.equals("Ljava/util/Map;"))) return false;
        }
        if (node.fields.stream().noneMatch(f -> f.name.equals("iris$shadowRenderListActive") && f.desc.equals("Z"))) return false;
        return true;
    }

    private static MethodInsnNode findClearCall(ClassNode node, MethodNode m) {
        MethodInsnNode call = null;
        boolean updated = false;
        for (var op : m.instructions) {
            if (!(op instanceof MethodInsnNode c)) continue;
            if (c.name.equals("onVertexSegmentChanged") && c.desc.equals("(I)V")) updated = true;
            if (c.name.endsWith("$iris$clearAllBatchesAfterGeometryChange") && c.owner.equals(node.name)) {
                if (!updated || call != null || c.getOpcode()!=INVOKEVIRTUAL || !c.desc.equals("(L"+node.name+";)V")) return null;
                call = c;
            }
        }
        return call;
    }

    private static void installBarriers(ClassNode node) {
        for (var x : node.methods) {
            switch (x.name) {
                case "getCachedBatch", "swapToRegularRenderList", "swapToShadowRenderList", "delete",
                     "onGeometryBufferChange", "onIndexBufferChange", "onIndexSegmentChange", "update" ->
                    x.instructions.insert(new MethodInsnNode(INVOKESTATIC,GUARD,"barrier","()V",false));
            }
        }
    }
}
