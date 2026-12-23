package io.github.hiveko.vanillafinest.fixes;

import io.github.hiveko.vanillafinest.fixes.clouds.CloudsToggle;
import io.github.hiveko.vanillafinest.fixes.gui.ButtonFocus;
import io.github.hiveko.vanillafinest.fixes.imageio.ImageIOCache;
import io.github.hiveko.vanillafinest.fixes.lights.ShaderHandLight;
import io.github.hiveko.vanillafinest.fixes.music.NextTrackKey;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vanilla Finest Fixes: fixes and small tweaks for the mods in the Vanilla Finest modpacks, in independent
 * modules, each bound to the mod versions the packs ship.
 * Each module only runs when the mod it works with is installed, in a version the module was made for
 * ({@link ModuleCheck}); otherwise that module does nothing. At start-up every active module is logged
 * ("... module active"), and a module whose mod has another version says why it is off.
 *
 * <ul>
 *   <li><b>Iris</b> (iris/): turns Improved Transparency (Fabulous graphics on 1.21.1) back on when
 *       shaders are disabled, if Iris turned it off for them; on 26.3 also the enchantment glint
 *       crash fix for Iris 1.11.7. Mixins only (see {@link MixinPlugin}).</li>
 *   <li><b>Better Clouds</b> (clouds/): toggle key, automatic Mellow cloud preset, Voxy cloud depth.
 *       Started here when Better Clouds and Fabric API are installed.</li>
 *   <li><b>Elytra Contrails</b> (elytratrails/): skips trail sampling for players and entities whose
 *       trails are switched off, and loops over players only. Mixins only.</li>
 *   <li><b>Touch'n Motion</b>: a seated player's head follows the player's facing instead of the
 *       camera, with every camera mod. Mixin only.</li>
 *   <li><b>Atmospherics</b> (atmospherics/, 26.3): Improved Transparency pipelines for Atmospherics
 *       2.6.8's AirHaze particles, which crash the game without them. Mixin only.</li>
 *   <li><b>ImageIO</b> (imageio/, always on): ImageIO's disk cache is turned off at start-up, so mods
 *       reading textures through ImageIO no longer create a temp file per image on the render thread.</li>
 *   <li><b>Button focus</b> (gui/, always on, needs Fabric API): a button or slider clicked with the mouse
 *       no longer stays highlighted (MC-259387). Off when the mod Button Fix is installed.</li>
 *   <li><b>Next music track</b> (music/, always on, needs Fabric API): a key binding that skips to a new
 *       background music track. Off when Simple Music Control is installed.</li>
 *   <li><b>Voxy</b> (voxy/, 26.2 and 26.3): lets the game stay on Vulkan with Voxy installed and
 *       switches Voxy off for that session. Mixins only.</li>
 *   <li><b>LambDynamicLights</b> (lights/, needs Iris and Fabric API): its first-person light is switched
 *       off while a shader pack is in use and back on afterwards.</li>
 *   <li><b>Shader particles</b> (shaders/, 26.x, needs Iris): the particles listed in the settings (the Nether
 *       air haze of the Vanilla Finest Atmosphere pack) are not spawned while a shader pack is in use. Mixin
 *       only; it logs its own "module active" line when the first particle is spawned.</li>
 * </ul>
 * Everything about translations (texts made translatable, the Hungarian packs) is in Vanilla Finest Translations.
 */
public class VanillaFinestFixes implements ClientModInitializer {
    public static final String MOD_ID = "vanilla-finest-fixes";
    public static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();

        if (ImageIOCache.init()) {
            LOGGER.info("ImageIO module active (ImageIO's disk cache is off, images are buffered in memory)");
        }

        if (loader.isModLoaded("fabric-api")) FlightWarmUp.init();

        if (ButtonFocus.init()) {
            LOGGER.info("Button focus module active (buttons and sliders let go of the focus after a mouse click, MC-259387)");
        } else if (loader.isModLoaded("buttonfix")) {
            LOGGER.info("Button focus module off: Button Fix is installed and does the same");
        }

        if (NextTrackKey.init()) {
            LOGGER.info("Next music track module active (key binding \"Next music track\")");
        } else if (loader.isModLoaded("simple_music_control")) {
            LOGGER.info("Next music track module off: Simple Music Control is installed and has its own key");
        }

        if (check("Iris", "iris")) {
            if (ModuleCheck.inThisVersion("iris.glint")) {
                if (ModuleCheck.matches("iris.glint")) {
                    LOGGER.info("Iris module active (with the enchantment glint fix for {})", ModuleCheck.expectedText("iris.glint"));
                } else {
                    LOGGER.info("Iris module active; its glint fix is off: made for {}, found {}",
                            ModuleCheck.expectedText("iris.glint"), ModuleCheck.installedVersion("iris"));
                }
            } else {
                LOGGER.info("Iris module active");
            }
        }

        if (check("Better Clouds", "betterclouds")) {
            if (loader.isModLoaded("fabric-api")) {
                CloudsToggle.init();
                LOGGER.info("Better Clouds module active");
            } else {
                LOGGER.warn("Better Clouds is installed but Fabric API is not; the Better Clouds module is off");
            }
        }

        if (check("LambDynamicLights", "lambdynlights") && loader.isModLoaded("iris")) {
            if (loader.isModLoaded("fabric-api")) {
                ShaderHandLight.init();
                LOGGER.info("LambDynamicLights module active (its first-person light is off while a shader pack is in use)");
            } else {
                LOGGER.warn("LambDynamicLights and Iris are installed but Fabric API is not; the LambDynamicLights module is off");
            }
        }

        if (check("Elytra Contrails", "elytratrails")) {
            LOGGER.info("Elytra Contrails module active");
        }

        if (check("Touch'n Motion", "touch_n_motion")) {
            LOGGER.info("Touch'n Motion module active");
        }

        if (check("Not Enough Animations", "notenoughanimations")) {
            LOGGER.info("Not Enough Animations module active (no powder snow search while gliding)");
        }

        if (ModuleCheck.inThisVersion("sodium.quadnames") && ModuleCheck.matches("sodium.quadnames")
                && io.github.hiveko.vanillafinest.fixes.sodium.SodiumQuadNames.oldNamesOnly()) {
            LOGGER.info("Sodium quad getter names module active (new names for Better Block Entities 1.4.1 and newer)");
        }

        if (check("Atmospherics", "atmospherics")) {
            LOGGER.info("Atmospherics module active (Improved Transparency pipelines for its AirHaze particles)");
        }

        if (check("Atmospherics", "atmospherics.mistlock")) {
            LOGGER.info("Atmospherics module active (its mist particle list is locked, so AsyncParticles cannot crash the air haze)");
        }

        if (check("AsyncParticles", "asyncparticles")) {
            LOGGER.info("AsyncParticles module active (GPU-drawn particles work with Iris 1.12.5 shader packs)");
        }

        if (check("Voxy", "voxy")) {
            LOGGER.info("Voxy module active");
        }

        if (check("Immersive Storms", "immersive-storms")) {
            LOGGER.info("Immersive Storms module active (smaller sandstorm grains)");
        }

        if (check("Cull Leaves", "cullleaves")) {
            LOGGER.info("Cull Leaves module active (inner-leaf check without temporary objects)");
        }

        if (check("Extreme Sound Muffler", "extremesoundmuffler")) {
            LOGGER.info("Extreme Sound Muffler module active (resource pack sounds in the All list)");
        }

        if (check("Skyboxify", "skyboxify")) {
            LOGGER.info("Skyboxify module active (its sky layers are drawn by the shader pack when one is on)");
        }

        if (check("Skin Shuffle", "skinshuffle")) {
            LOGGER.info("Skin Shuffle module active (skin keys follow the list order, title button on the bottom row)");
            if (ModuleCheck.matches("skinshuffle.preview")) {
                LOGGER.info("Skin Shuffle preview head follows the mouse with an animated player model");
            }
        }

        if (check("Head Browser", "headbrowser")) {
            LOGGER.info("Head Browser module active (heads, the browse key and the pause-screen button only in creative)");
        }

        if (check("Enchanted's Sodium Options", "enchanteds_sodium_options")) {
            LOGGER.info("Enchanted's Sodium Options module active (its tooltips are drawn as normal tooltips)");
        }

    }

    /**
     * True when the module is in this jar and its mod is installed in a version it was made for. When the
     * mod is installed in another version, logs that the module is off. Nothing is logged without the mod.
     */
    private static boolean check(String module, String key) {
        if (!ModuleCheck.inThisVersion(key) || !FabricLoader.getInstance().isModLoaded(ModuleCheck.modId(key))) {
            return false;
        }
        if (ModuleCheck.matches(key)) {
            return true;
        }
        LOGGER.warn("{} module off: made for {}, found {}", module, ModuleCheck.expectedText(key),
                ModuleCheck.installedVersion(ModuleCheck.modId(key)));
        return false;
    }
}
