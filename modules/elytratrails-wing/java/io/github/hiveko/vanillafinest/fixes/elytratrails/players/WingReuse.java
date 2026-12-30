package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import dbrighthd.elytratrails.compat.ModStatuses;
import dbrighthd.elytratrails.util.FlashBackUtil;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;

public final class WingReuse {
    private WingReuse() {}
    public static final ThreadLocal<WingFrame<AvatarRenderState>> FRAME = ThreadLocal.withInitial(WingFrame::new);

    public static AvatarRenderState tryCopy(EntityRenderer<?, ?> renderer, Entity player,
                                             EntityRenderState blank, float partial) {
        if (player.getClass() != LocalPlayer.class) return null;
        var mc = Minecraft.getInstance();
        // The disposable world-entry sampler reaches this before the first glide.
        if (!prepared) prepare();
        var dispatcher = mc.getEntityRenderDispatcher();
        var skinRenderer = dispatcher.getRenderer(player);
        var state = FRAME.get().take(mc.level, player, skinRenderer, partial);
        if (invalidRenderTypes(state, blank, renderer) || invalidFlight(mc, player, state)
                || ModStatuses.CPM_LOADED || FlashBackUtil.isInReplay()
                // Contrails starts with a blank slim state. Submission uses the actual skin.
                || skinRenderer == null || !avatarRenderer(skinRenderer.getClass())
                || dispatcher.getRenderer(state) != skinRenderer
                || !(state instanceof WingCopy source)) {
            return miss();
        }
        if (!Cosmetics.available()) {
            return miss();
        }
        var copy = source.vf$copyForWing();
        if (invalidCopy(copy, state, player)) {
            return miss();
        }
        return copy;
    }

    private static AvatarRenderState miss() {
        if (Counts.ON) Counts.recordWingMiss();
        return null;
    }

    private static boolean invalidCopy(AvatarRenderState copy, AvatarRenderState state, Entity player) {
        return !distinctCopy(copy, state)
                || !WingAttachments.detach(copy)
                || !TextureState.initialize(copy, player);
    }

    static boolean distinctCopy(Object copy, Object state) {
        return copy != null && copy != state;
    }

    private static boolean invalidRenderTypes(AvatarRenderState state, EntityRenderState blank, EntityRenderer<?, ?> renderer) {
        return state == null || !avatarState(state.getClass()) || !avatarState(blank.getClass())
                || !avatarRenderer(renderer.getClass());
    }

    static boolean avatarState(Class<?> type) {
        return type == AvatarRenderState.class;
    }

    static boolean avatarRenderer(Class<?> type) {
        return type == AvatarRenderer.class;
    }

    private static boolean invalidFlight(Minecraft mc, Entity player, AvatarRenderState state) {
        return mc.player != player || player.level() != mc.level || mc.getCameraEntity() != player
                || invalidGlide(state.id, player.getId(), state.isFallFlying) || !mc.player.isFallFlying()
                || invalidPose(state.isPassenger, state.isSpectator, state.leashStates);
    }

    static boolean invalidGlide(int stateId, int playerId, boolean flying) {
        return stateId != playerId || !flying;
    }

    static boolean invalidPose(boolean passenger, boolean spectator, Object leashStates) {
        return passenger || spectator || leashStates != null;
    }

    private static boolean reported;
    public static void submitted() {
        if (Counts.ON) Counts.recordWingHit();
        if (!reported) {
            reported = true;
            LoggerFactory.getLogger("Modpack Patches").info("Contrails reused local player state for wing submission");
        }
    }

    private static boolean prepared;

    private static void prepare() {
        // Only the wing mixin calls this. Do not initialize a dummy avatar or touch the live pose.
        Cosmetics.available();
        TextureState.prepare();
        WingAttachments.prepare();
        prepared = true;
    }

    // The snapshot is part of the shallow copy. WingFrame enforces frame identity.
    // In Essential 1.5.3, the snapshot forwards pose setters to the live player.
    static final class Cosmetics {
        private static final boolean AVAILABLE = check();

        static boolean available() { return AVAILABLE; }

        static boolean check() {
            var loader = FabricLoader.getInstance();
            if (!loader.isModLoaded("essential-container") && !loader.isModLoaded("essential")) return true;
            String version = loader.getModContainer("essential")
                    .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unavailable");
            if ("1.5.3".equals(version)) {
                try {
                    var holder = Class.forName("gg.essential.mixins.impl.client.model.PlayerEntityRenderStateExt",
                            false, WingReuse.class.getClassLoader());
                    if (holder.isAssignableFrom(AvatarRenderState.class)
                            && holder.getMethod("essential$getCosmetics").getReturnType().getName()
                            .equals("gg.essential.cosmetics.CosmeticsRenderState$Snapshot")) return true;
                } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
                    // Report once below, also when the injection is absent.
                }
            }
            LoggerFactory.getLogger("Modpack Patches").warn(
                    "Contrails wing reuse unavailable for Essential {} or its snapshot API. Using normal extraction.",
                    version);
            return false;
        }
    }

    // ETF stores a back-reference to the avatar, and EMF writes per-model state there.
    // Recreate that context exactly as ETF does on extraction. ETF is optional.
    static final class TextureState {
        private static final boolean ETF = FabricLoader.getInstance().isModLoaded("entity_texture_features");
        private static final MethodHandle INIT = resolve();
        private static boolean failed;
        static void prepare() { /* Class initialization resolves INIT once. */ }
        private static MethodHandle resolve() {
            if (!ETF) return null;
            try {
                var holder = Class.forName("traben.entity_texture_features.features.state.HoldsETFRenderState");
                var entity = Class.forName("traben.entity_texture_features.utils.ETFEntity");
                return MethodHandles.publicLookup().findVirtual(holder, "etf$initState",
                        MethodType.methodType(void.class, entity)).asType(
                        MethodType.methodType(void.class, AvatarRenderState.class, Entity.class));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LoggerFactory.getLogger("Modpack Patches").warn("Wing reuse unavailable for this ETF API", e);
                return null;
            }
        }
        static boolean initialize(AvatarRenderState target, Entity entity) {
            if (!ETF) return true;
            if (INIT == null || failed) return false;
            try {
                INIT.invokeExact(target, entity);
                return true;
            } catch (Throwable problem) {
                if (problem instanceof Error error && !(error instanceof LinkageError)) throw error;
                failed = true;
                LoggerFactory.getLogger("Modpack Patches").warn("Wing reuse disabled after ETF initialization failed", problem);
                return false;
            }
        }
    }
}
