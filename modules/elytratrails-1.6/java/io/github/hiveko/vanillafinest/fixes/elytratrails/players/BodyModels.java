package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters.PartChildren;
import io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters.SpawnerTest;
import net.minecraft.client.model.geom.ModelPart;

/** A reload publishes a fresh cache. Registrations on a worker never mutate the render thread's map. */
public final class BodyModels {
    private BodyModels() {}
    private static volatile ThreadLocal<EmptyModels<ModelPart>> trees = fresh();

    private static ThreadLocal<EmptyModels<ModelPart>> fresh() {
        return ThreadLocal.withInitial(() -> new EmptyModels<>(
                part -> ((PartChildren) (Object) part).vf$children(), SpawnerTest::vf$isEmitter));
    }

    public static boolean empty(ModelPart root) { return trees.get().empty(root); }
    public static void reload() { trees = fresh(); }
}
