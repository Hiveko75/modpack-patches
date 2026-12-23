package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Isolate Fabric and mod attachment tables. Keep their key semantics and existing entries. */
final class WingAttachments {
    private WingAttachments() {}
    private static final Field[] TABLES = tables();

    static void prepare() { /* Class initialization resolves TABLES once. */ }

    private static Field[] tables() {
        var fields = new ArrayList<Field>();
        try {
            for (Class<?> type = AvatarRenderState.class; type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    int flags = field.getModifiers();
                    if (Modifier.isStatic(flags) || !Map.class.isAssignableFrom(field.getType())) continue;
                    if (Modifier.isFinal(flags) || !field.trySetAccessible()) return null;
                    fields.add(field);
                }
            }
            return fields.toArray(Field[]::new);
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    static boolean detach(AvatarRenderState copy) {
        if (TABLES == null) return false;
        try {
            for (Field table : TABLES) {
                Object map = table.get(copy);
                if (map == null) continue;
                if (map.getClass() == Reference2ObjectOpenHashMap.class) {
                    table.set(copy, ((Reference2ObjectOpenHashMap<?, ?>) map).clone());
                } else if (map.getClass() == HashMap.class) {
                    table.set(copy, ((HashMap<?, ?>) map).clone());
                } else {
                    return false;
                }
            }
            return true;
        } catch (IllegalAccessException | RuntimeException unavailable) {
            return false;
        }
    }
}
