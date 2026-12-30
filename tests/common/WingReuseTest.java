package io.github.hiveko.vanillafinest.fixes.elytratrails.players;

import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WingReuseTest {
    @Test
    void copyMustHaveIndependentIdentityEvenWhenEqual() {
        record State(int id) {}
        var original = new State(7);
        assertFalse(WingReuse.distinctCopy(null, original));
        assertFalse(WingReuse.distinctCopy(original, original));
        assertTrue(WingReuse.distinctCopy(new State(7), original));
    }

    @Test
    void requiresExactAvatarTypesWithoutInitializingGameObjects() {
        assertTrue(WingReuse.avatarState(AvatarRenderState.class));
        assertFalse(WingReuse.avatarState(EntityRenderState.class));
        assertTrue(WingReuse.avatarRenderer(AvatarRenderer.class));
        assertFalse(WingReuse.avatarRenderer(EntityRenderer.class));
    }

    @Test
    void rejectsStaleFlightOrIncompatiblePose() {
        assertFalse(WingReuse.invalidGlide(7, 7, true));
        assertTrue(WingReuse.invalidGlide(6, 7, true));
        assertTrue(WingReuse.invalidGlide(7, 7, false));
        assertFalse(WingReuse.invalidPose(false, false, null));
        assertTrue(WingReuse.invalidPose(true, false, null));
        assertTrue(WingReuse.invalidPose(false, true, null));
        assertTrue(WingReuse.invalidPose(false, false, List.of()));
    }

    @Test
    void essentialWithoutVerifiableSnapshotFallsBack() {
        var loader = mock(FabricLoader.class);
        try (var fabric = mockStatic(FabricLoader.class)) {
            fabric.when(FabricLoader::getInstance).thenReturn(loader);
            assertTrue(WingReuse.Cosmetics.check());
            when(loader.isModLoaded("essential-container")).thenReturn(true);
            assertFalse(WingReuse.Cosmetics.check());
            when(loader.isModLoaded("essential-container")).thenReturn(false);
            when(loader.isModLoaded("essential")).thenReturn(true);
            assertFalse(WingReuse.Cosmetics.check());
        }
    }
}
