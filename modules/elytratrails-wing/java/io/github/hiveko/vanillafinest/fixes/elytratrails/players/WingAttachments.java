package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Isolate Fabric and mod attachment tables. Keep their key semantics and existing entries. */
final class WingAttachments<T> {
    private static final WingAttachments<AvatarRenderState> AVATAR = new WingAttachments<>(AvatarRenderState.class);
    // An empty array is safe. Failed discovery must instead disable reuse.
    private final Optional<Field[]> tables;

    WingAttachments(Class<T> stateType) {
        tables = discover(stateType);
    }

    static void prepare() { /* Class initialization resolves the avatar layout once. */ }

    private static Optional<Field[]> discover(Class<?> stateType) {
        var fields = new ArrayList<Field>();
        try {
            for (Class<?> type = stateType; type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    int flags = field.getModifiers();
                    if (Modifier.isStatic(flags) || !Map.class.isAssignableFrom(field.getType())) continue;
                    if (Modifier.isFinal(flags) || !field.trySetAccessible()) return Optional.empty();
                    fields.add(field);
                }
            }
            return Optional.of(fields.toArray(Field[]::new));
        } catch (RuntimeException | LinkageError unavailable) {
            return Optional.empty();
        }
    }

    static boolean detach(AvatarRenderState copy) {
        return AVATAR.detachFrom(copy);
    }

    boolean detachFrom(T copy) {
        if (tables.isEmpty()) return false;
        try {
            for (Field table : tables.orElseThrow()) {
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
