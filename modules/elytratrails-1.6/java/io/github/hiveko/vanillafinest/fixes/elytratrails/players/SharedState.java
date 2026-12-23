package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Only inside one private player pass. Nested passes must use their own game extraction. */
public final class SharedState {
    private SharedState() {}
    public static final ThreadLocal<Scope> LOCAL = ThreadLocal.withInitial(Scope::new);

    public static final class Scope {
        public final PlayerRules.Extraction<EntityRenderState> extraction = new PlayerRules.Extraction<>();
        public int depth;
    }
}
