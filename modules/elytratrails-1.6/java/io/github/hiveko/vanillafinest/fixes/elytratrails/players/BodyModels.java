package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters.PartChildren;
import io.github.hiveko.vanillafinest.fixes.mixin.elytratrails.players.emitters.SpawnerTest;
import net.minecraft.client.model.geom.ModelPart;

/** A reload publishes a fresh cache. Registrations on a worker never mutate the render thread's map. */
public final class BodyModels {
    private BodyModels() {}
    private static final ReloadableCache<EmptyModels<ModelPart>> TREES =
            new ReloadableCache<>(() -> new EmptyModels<>(
                    part -> ((PartChildren) (Object) part).vf$children(), SpawnerTest::vf$isEmitter));

    public static boolean empty(ModelPart root) { return TREES.get().empty(root); }
    public static void reload() { TREES.invalidate(); }
}
