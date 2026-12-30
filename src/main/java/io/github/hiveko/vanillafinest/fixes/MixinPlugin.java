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
 * mixin.cullleaves.* Cull Leaves, mixin.esm.* Extreme Sound Muffler and mixin.betterclouds.*
 * Better Clouds (26.2: Better Clouds 1.14). Otherwise they are skipped, so nothing fails at startup.
 * mixin.sodium.QuadGetterNamesMixin (26.3) also needs a Sodium that still has the old getter names
 * ({@code SodiumQuadNames}).
 *
 * <p>The translation modules (hard-coded texts, data pack texts, shader menu texts, Gnetum, Extreme Sound
 * Muffler's names and search, the editors) are in Modpack Translations.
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
        if ("elytratrails.players".equals(key)) {
            return playerTrialEnabled(key, mixinClassName);
        }
        if ("flashback".equals(key) && FabricLoader.getInstance().isModLoaded("flashback-settings")) {
            return false; // Flashback Settings moves the replay button itself
        }
        if ("sodium.quadnames".equals(key) && !io.github.hiveko.vanillafinest.fixes.sodium.SodiumQuadNames.oldNamesOnly()) {
            return false; // this Sodium already has the new getter names (every 0.9.3 build reports "0.9.3")
        }
        if ("touch_n_motion".equals(key) && PatchOwners.motion()) return false;
        return key == null || ModuleCheck.matches(key);
    }

    private static boolean playerTrialEnabled(String key, String mixinClassName) {
        // Keep the existing first-person and entry hooks on their normal version checks.
        // Only independent player trials need this extra bridge guard.
        var loader = FabricLoader.getInstance();
        if ((loader.isModLoaded("emf_compat_essential") || loader.isModLoaded("essential_emf_compat"))
                && (loader.isModLoaded("essential-container") || loader.isModLoaded("essential"))
                && !supportsAllPlayerTrials(ModuleCheck.numberPart(ModuleCheck.installedVersion("elytratrails"))))
            return false;
        // Each experiment has its own package and startup switch. None apply by default.
        int end = mixinClassName.lastIndexOf('.');
        String trial = mixinClassName.substring(mixinClassName.lastIndexOf('.', end - 1) + 1, end);
        return ModuleCheck.matches(key) && PlayerTrials.ENABLED.contains(trial);
    }

    private static boolean supportsAllPlayerTrials(String version) {
        return "1.6.11".equals(version) || "1.6.12".equals(version);
    }

    // Only loaded if the player mixins match the installed Contrails version.
    private static final class PlayerTrials {
        private static final List<String> MODES = List.of("flight", "settings", "snap", "extract", "emitters", "wing");
        private static final Set<String> ENABLED = read();

        private static void readSelector(Set<String> selected, System.Logger log) {
            var file = FabricLoader.getInstance().getConfigDir().resolve("contrails-test.txt");
            try {
                String mode = java.nio.file.Files.readString(file).replace("\uFEFF", "")
                        .strip().toLowerCase(java.util.Locale.ROOT);
                if (MODES.contains(mode)) selected.add(mode);
                else if (!mode.equals("baseline"))
                    log.log(System.Logger.Level.WARNING, "Unknown contrails-test.txt mode. Using baseline.");
            } catch (java.nio.file.NoSuchFileException absent) {
                // Baseline also works without a selector file.
            } catch (java.io.IOException e) {
                log.log(System.Logger.Level.WARNING, "Cannot read contrails-test.txt. Using baseline.", e);
            }
        }

        private static Set<String> read() {
            var log = System.getLogger("VanillaFinestFixes");
            var selected = new java.util.LinkedHashSet<String>();
            boolean override = false;
            for (String mode : MODES) {
                String property = "vf.players." + mode;
                override |= System.getProperty(property) != null;
                if (Boolean.getBoolean(property)) selected.add(mode);
            }
            if (!override) readSelector(selected, log);
            // Never report an optimization active if its mixins are absent from this game version.
            String version = ModuleCheck.numberPart(ModuleCheck.installedVersion("elytratrails"));
            Set<String> supported = supportsAllPlayerTrials(version) ? Set.copyOf(MODES) : switch (version) {
                case "1.6.9", "1.6.91" -> Set.of("settings", "snap", "flight", "extract", "emitters");
                case "1.5.1" -> Set.of("settings", "snap");
                default -> Set.of("settings");
            };
            selected.removeIf(mode -> {
                if (supported.contains(mode)) return false;
                log.log(System.Logger.Level.WARNING, "Contrails trial unavailable here: " + mode);
                return true;
            });
            if (selected.contains("wing") && selected.remove("extract")) {
                log.log(System.Logger.Level.WARNING, "Wing and body reuse are separate trials. Using wing.");
            }
            boolean stats = Boolean.getBoolean("vf.players.stats") && supported.contains("flight");
            log.log(System.Logger.Level.INFO, "Contrails player test = "
                    + (selected.isEmpty() ? "baseline" : String.join("+", selected))
                    + ", stats = " + stats + ", JVM override = " + override);
            if (stats) selected.add("stats");
            return Set.copyOf(selected);
        }
    }

    /** The {@link ModuleCheck} key a mixin belongs to, or null for mixins that always apply. */
    static String moduleKey(String mixinClassName) {
        String key = shaderAndTrailKey(mixinClassName);
        if (key != null) return key;
        key = integrationKey(mixinClassName);
        if (key != null) return key;
        key = appearanceKey(mixinClassName);
        if (key != null) return key;
        if (mixinClassName.endsWith(".mixin.polytone.GpuParticlesMixin")
                || mixinClassName.endsWith(".mixin.polytone.LevelRendererGpuParticlesMixin")) return "polytone.gpu";
        if (mixinClassName.endsWith(".mixin.polytone.PlayerEmittersWorldFrameMixin")) return "polytone.player_emitters";
        if (mixinClassName.contains(".mixin.polytone.")) return "polytone";
        if (mixinClassName.contains(".mixin.esm.")) return "extremesoundmuffler";
        if (mixinClassName.endsWith(".mixin.weather.SodiumWeatherRangeMixin")) return "sodium.weather";
        if (mixinClassName.endsWith(".mixin.sodium.QuadGetterNamesMixin")) return "sodium.quadnames";
        return null;
    }

    private static String shaderAndTrailKey(String mixinClassName) {
        if (mixinClassName.endsWith(".mixin.iris.GlintTexturesMixin")) return "iris.glint";
        if (mixinClassName.endsWith(".mixin.iris.PipPrepareMixin") || mixinClassName.endsWith(".mixin.iris.IrisPipDepthMixin")) return "iris.pipdepth";
        if (mixinClassName.contains(".mixin.iris.")) return "iris";
        if (mixinClassName.endsWith(".mixin.elytratrails.SnapCountMixin")) return "elytratrails.snapcount";
        if (mixinClassName.endsWith(".mixin.elytratrails.TrailPipelinesMixin")) return "elytratrails.pipelines";
        if (mixinClassName.contains(".mixin.elytratrails.players.")) return "elytratrails.players";
        if (mixinClassName.contains(".mixin.elytratrails.")) return "elytratrails";
        return null;
    }

    private static String integrationKey(String mixinClassName) {
        if (mixinClassName.contains(".mixin.touchnmotion.")) return "touch_n_motion";
        if (mixinClassName.contains(".mixin.notenoughanimations.")) return "notenoughanimations";
        if (mixinClassName.contains(".mixin.voxy.")) return "voxy";
        if (mixinClassName.endsWith(".mixin.atmospherics.MistListLockMixin")) return "atmospherics.mistlock";
        if (mixinClassName.contains(".mixin.atmospherics.")) return "atmospherics";
        if (mixinClassName.contains(".mixin.eso.")) return "enchanteds_sodium_options";
        if (mixinClassName.contains(".mixin.headbrowser.")) return "headbrowser";
        if (mixinClassName.contains(".mixin.immersivestorms.")) return "immersive-storms";
        if (mixinClassName.contains(".mixin.betterclouds.")) return "betterclouds";
        if (mixinClassName.contains(".mixin.flashback.")) return "flashback";
        return null;
    }

    private static String appearanceKey(String mixinClassName) {
        if (mixinClassName.endsWith(".mixin.skinshuffle.EmfHeadAnglesMixin")
                || mixinClassName.endsWith(".mixin.skinshuffle.PictureInPictureRendererMixin")
                || mixinClassName.endsWith(".mixin.skinshuffle.OpenCarouselButtonMixin")) return "skinshuffle.preview";
        if (mixinClassName.contains(".mixin.skinshuffle.PreviewClock")) return "skinshuffle.clock";
        if (mixinClassName.contains(".mixin.skinshuffle.")) return "skinshuffle";
        if (mixinClassName.contains(".mixin.cullleaves.")) return "cullleaves";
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
            org.slf4j.LoggerFactory.getLogger("Modpack Patches").info("Voxy shader fix hooked into {}", targetClassName);
        }
    }
}
