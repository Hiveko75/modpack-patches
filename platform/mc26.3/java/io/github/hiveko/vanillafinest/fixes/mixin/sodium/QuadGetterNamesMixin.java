package io.github.hiveko.vanillafinest.fixes.mixin.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Sodium 0.9.3-beta.1 (26.3): gives its quad getters the names later builds use, so that Better Block
 * Entities 1.4.1 and newer can run on it.
 *
 * <p>Later builds of Sodium 0.9.3 renamed {@code getX}, {@code getY}, {@code getZ}, {@code getTexU} and
 * {@code getTexV} of {@code QuadViewImpl} to {@code sodium$getX} and so on; the code inside them is the
 * same in 0.9.3-beta.1 and 0.9.4. Better Block Entities calls the new names (in {@code BBEEmitter} and
 * {@code QuadTransform}) and otherwise uses nothing that 0.9.3-beta.1 lacks. The 26.3 pack has to stay
 * on 0.9.3-beta.1 because of Iris 1.11.7 and Voxy 0.2.20. Each new name here calls the old one.
 *
 * <p>Applied only while {@code QuadViewImpl} has the old names and not the new ones
 * ({@code SodiumQuadNames}, asked by the mixin plugin), so a newer Sodium is left alone. The pack lifts
 * Better Block Entities' Sodium requirement in {@code config/fabric_loader_dependencies.json}. Both go
 * when the pack's Sodium is updated.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.QuadViewImpl", remap = false)
public abstract class QuadGetterNamesMixin {
    @Shadow(remap = false)
    public abstract float getX(int vertexIndex);

    @Shadow(remap = false)
    public abstract float getY(int vertexIndex);

    @Shadow(remap = false)
    public abstract float getZ(int vertexIndex);

    @Shadow(remap = false)
    public abstract float getTexU(int vertexIndex);

    @Shadow(remap = false)
    public abstract float getTexV(int vertexIndex);

    public float sodium$getX(int vertexIndex) {
        return getX(vertexIndex);
    }

    public float sodium$getY(int vertexIndex) {
        return getY(vertexIndex);
    }

    public float sodium$getZ(int vertexIndex) {
        return getZ(vertexIndex);
    }

    public float sodium$getTexU(int vertexIndex) {
        return getTexU(vertexIndex);
    }

    public float sodium$getTexV(int vertexIndex) {
        return getTexV(vertexIndex);
    }
}
