package io.github.hiveko.vanillafinest.fixes;

import java.util.List;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Applies each module's mixins only when the mod it belongs to is installed in a version the module was
 * made for ({@link ModuleCheck}): mixin.iris.* needs Iris (GlintTexturesMixin: the Iris version with the
 * glint bug), mixin.voxy.* Voxy, mixin.elytratrails.* Elytra Contrails, mixin.touchnmotion.* Touch'n
 * Motion, mixin.notenoughanimations.* Not Enough Animations, mixin.atmospherics.* Atmospherics, mixin.eso.* Enchanted's Sodium Options, mixin.headbrowser.*
 * Head Browser, mixin.flashback.* Flashback (not with Flashback Settings), mixin.skinshuffle.* Skin Shuffle,
 * mixin.cullleaves.* Cull Leaves, mixin.skyboxify.* Skyboxify, mixin.esm.* Extreme Sound Muffler and mixin.betterclouds.*
 * Better Clouds (26.2: Better Clouds 1.14). Otherwise they are skipped, so nothing fails at startup.
 * mixin.sodium.QuadGetterNamesMixin (26.3) also needs a Sodium that still has the old getter names
 * ({@code SodiumQuadNames}).
 *
 * <p>The translation modules (hard-coded texts, data pack texts, shader menu texts, Gnetum, Extreme Sound
 * Muffler's names and search, the editors) are in Vanilla Finest Translations.
 */
public class MixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String key = moduleKey(mixinClassName);
        if ("flashback".equals(key) && FabricLoader.getInstance().isModLoaded("flashback-settings")) {
            return false; // Flashback Settings moves the replay button itself
        }
        if ("sodium.quadnames".equals(key) && !io.github.hiveko.vanillafinest.fixes.sodium.SodiumQuadNames.oldNamesOnly()) {
            return false; // this Sodium already has the new getter names (every 0.9.3 build reports "0.9.3")
        }
        return key == null || ModuleCheck.matches(key);
    }

    /** The {@link ModuleCheck} key a mixin belongs to, or null for mixins that always apply. */
    static String moduleKey(String mixinClassName) {
        if (mixinClassName.endsWith(".mixin.iris.GlintTexturesMixin")) return "iris.glint";
        if (mixinClassName.endsWith(".mixin.iris.PipPrepareMixin") || mixinClassName.endsWith(".mixin.iris.IrisPipDepthMixin")) return "iris.pipdepth";
        if (mixinClassName.contains(".mixin.iris.")) return "iris";
        if (mixinClassName.endsWith(".mixin.elytratrails.TrailPipelinesMixin")) return "elytratrails.pipelines";
        if (mixinClassName.contains(".mixin.elytratrails.")) return "elytratrails";
        if (mixinClassName.contains(".mixin.touchnmotion.")) return "touch_n_motion";
        if (mixinClassName.contains(".mixin.notenoughanimations.")) return "notenoughanimations";
        if (mixinClassName.contains(".mixin.voxy.")) return "voxy";
        if (mixinClassName.endsWith(".mixin.atmospherics.MistListLockMixin")) return "atmospherics.mistlock";
        if (mixinClassName.contains(".mixin.asyncparticles.")) return "asyncparticles";
        if (mixinClassName.contains(".mixin.atmospherics.")) return "atmospherics";
        if (mixinClassName.contains(".mixin.eso.")) return "enchanteds_sodium_options";
        if (mixinClassName.contains(".mixin.headbrowser.")) return "headbrowser";
        if (mixinClassName.contains(".mixin.immersivestorms.")) return "immersive-storms";
        if (mixinClassName.contains(".mixin.betterclouds.")) return "betterclouds";
        if (mixinClassName.contains(".mixin.flashback.")) return "flashback";
        if (mixinClassName.endsWith(".mixin.skinshuffle.EmfHeadAnglesMixin")
                || mixinClassName.endsWith(".mixin.skinshuffle.PictureInPictureRendererMixin")
                || mixinClassName.endsWith(".mixin.skinshuffle.OpenCarouselButtonMixin")) return "skinshuffle.preview";
        if (mixinClassName.contains(".mixin.skinshuffle.PreviewClock")) return "skinshuffle.clock";
        if (mixinClassName.contains(".mixin.skinshuffle.")) return "skinshuffle";
        if (mixinClassName.contains(".mixin.cullleaves.")) return "cullleaves";
        if (mixinClassName.contains(".mixin.skyboxify.")) return "skyboxify";
        if (mixinClassName.endsWith(".mixin.polytone.GpuParticlesMixin")
                || mixinClassName.endsWith(".mixin.polytone.LevelRendererGpuParticlesMixin")) return "polytone.gpu";
        if (mixinClassName.endsWith(".mixin.polytone.PlayerEmittersWorldFrameMixin")) return "polytone.player_emitters";
        if (mixinClassName.contains(".mixin.polytone.")) return "polytone";
        if (mixinClassName.contains(".mixin.esm.")) return "extremesoundmuffler";
        if (mixinClassName.endsWith(".mixin.weather.SodiumWeatherRangeMixin")) return "sodium.weather";
        if (mixinClassName.endsWith(".mixin.sodium.QuadGetterNamesMixin")) return "sodium.quadnames";
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.contains(".mixin.voxy.Iris")) {
            org.slf4j.LoggerFactory.getLogger("Vanilla Finest Fixes").info("Voxy shader fix hooked into {}", targetClassName);
        }
    }
}
