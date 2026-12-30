package io.github.hiveko.vanillafinest.fixes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SelectionTest {
    @Test
    void specificHooksWinBeforePackageDefaults() {
        String prefix = "example.mixin.";
        assertEquals("iris.glint", MixinPlugin.moduleKey(prefix + "iris.GlintTexturesMixin"));
        assertEquals("iris", MixinPlugin.moduleKey(prefix + "iris.Other"));
        assertEquals("elytratrails.players", MixinPlugin.moduleKey(prefix + "elytratrails.players.settings.SettingsReloadMixin"));
        assertEquals("elytratrails", MixinPlugin.moduleKey(prefix + "elytratrails.TrailManagerMixin"));
        assertEquals("atmospherics.mistlock", MixinPlugin.moduleKey(prefix + "atmospherics.MistListLockMixin"));
        assertEquals("skinshuffle.preview", MixinPlugin.moduleKey(prefix + "skinshuffle.EmfHeadAnglesMixin"));
        assertEquals("polytone.gpu", MixinPlugin.moduleKey(prefix + "polytone.GpuParticlesMixin"));
        assertNull(MixinPlugin.moduleKey(prefix + "unrelated.Other"));
    }

    @Test
    void optionalClassesRequireTheirOwnerAndKeepOrder() {
        var loaded = new ArrayList<String>();
        FlightClasses.select("contrails", key -> key.equals("elytratrails.model"), loaded::add);
        assertTrue(loaded.isEmpty());
        var enabled = Set.of("elytratrails", "presencefootsteps.preload");
        FlightClasses.select("footsteps, contrails,contrails", enabled::contains, loaded::add);
        assertEquals(List.of("dbrighthd.elytratrails.util.ModelTransformationUtil",
                "dbrighthd.elytratrails.rendering.WingTipSampler",
                "eu.ha3.presencefootsteps.world.Substrates"), loaded);
    }
}
