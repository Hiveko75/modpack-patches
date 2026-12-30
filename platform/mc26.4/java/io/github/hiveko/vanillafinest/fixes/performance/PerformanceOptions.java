package io.github.hiveko.vanillafinest.fixes.performance;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.PatchOwners;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Checked at mixin selection. No optional library classes in the selection path. */
public record PerformanceOptions(boolean flightClasses, boolean terrain, boolean skyFade,
        boolean airHaze, boolean floatPass, boolean fxaaPreload, boolean cameraSections) {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");

    static boolean flag(String name, boolean fallback) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, Boolean.toString(fallback)).trim());
    }

    // Verification compares the candidate with a real clone and always publishes vanilla's result.
    private static final String LIGHT_PAGES = FixesSettings.get("performance.lightCopyPages", "true").trim();
    public static final boolean VERIFY_LIGHT_PAGES = "verify".equalsIgnoreCase(LIGHT_PAGES);
    static final boolean LIGHT_PAGES_ENABLED = VERIFY_LIGHT_PAGES || Boolean.parseBoolean(LIGHT_PAGES);

    public static final PerformanceOptions ACTIVE = read();

    boolean preload() {
        return flightClasses || terrain || skyFade || airHaze || fxaaPreload;
    }

    private static PerformanceOptions read() {
        boolean flight = flag("flightClasses", true);
        boolean terrain = flag("terrainPipelines", true);
        boolean fade = flag("skyFadePipelines", true);
        boolean haze = flag("airHazePipeline", true);
        boolean fxaa = flag("fxaaPreload", true);
        boolean camera = flag("cameraSections", true);
        boolean game = matches("minecraft", "26.4.1",
                "net/minecraft/client/Minecraft.class",
                "6B107B7EDCD50E0221702B2C1DCA20176E21424A8F504FF36E494CA118D57747",
                "com/mojang/blaze3d/pipeline/PipelineCache$Key.class",
                "67E74F2CF89F573E9755AC6FBA56EDE7B23F733093B74893B21C355DF9AFBF77",
                "net/minecraft/client/renderer/RenderPassLayouts.class",
                "426287605497AEFC2C64752FE1C83A2C86826C7CF45BDFA423458508F6D5DB20",
                "com/mojang/blaze3d/systems/RenderSystem.class",
                "2D5F2D23650F67ED2FF69651FE624840D0E07DEFC982B00BE5E76B6C6B541921",
                "com/mojang/blaze3d/pipeline/RenderPipeline.class",
                "032BC606893B95AA0335EF5C34FC8D37547D1E405B419D28404D2E266F539305",
                "com/mojang/blaze3d/pipeline/PipelineCache.class",
                "949951894EC2926D64A4A567CADCE582116B33A9D16578277061D0E2EF65E0B8");
        boolean cbbg = supportsCbbg(terrain, fade, haze, game);
        // This version of Atmospherics owns the layer. There is no public registration map.
        boolean ambient = supportsAmbientLayer(haze, game);
        haze = supportsHaze(haze, ambient);
        boolean sodium = supportsSodium(terrain, fade, game);
        // Retain the checked legacy path only for old Presentation Tweaks jars.
        boolean nativeFade = PatchOwners.presentation("skyfade/TerrainFadePreload");
        boolean allowFloat = cbbg && (sodium && (terrain || fade) || haze);
        fade = supportsFade(fade, sodium, nativeFade);
        fxaa = supportsFxaa(fxaa, game);
        camera = supportsCamera(camera, game);
        terrain = sodium && terrain;
        return new PerformanceOptions(game && flight, terrain, fade, haze,
                allowFloat, fxaa, camera);
    }

    private static boolean supportsCbbg(boolean terrain, boolean fade, boolean haze, boolean game) {
        return game && (terrain || fade || haze) && FabricLoader.getInstance().isModLoaded("cbbg")
                && (PatchOwners.floatApi() || matches("cbbg", "1.5.0+mc26.4-fabric",
                "com/qb20nh/cbbg/mixin/PipelineCacheMixin.class",
                "1998BDC0C6DD38A394EA3255E317393A2519619B46B379B6CD4CBF830BAE3391",
                "com/qb20nh/cbbg/render/g.class",
                "1791E850DC872E7215A4C20BFF402E0C0A5696B4D1E3643C5E9C93F8EB720572",
                "com/qb20nh/cbbg/b/a.class",
                "9FB1097A632C00C00310AD2561A88FA837F7B485D4B60AFE7666A50CCED90B67",
                "com/qb20nh/cbbg/b/a$d.class",
                "EE019646078A3E3CD904F4262E324C80F91A5D0601AD12164CEA66912C5E66A6",
                "com/qb20nh/cbbg/render/h.class",
                "D1FF01EA3716515D04BA5314A78137F53601BD6B8FD65734E143605ED8E2CD34",
                "com/qb20nh/cbbg/CbbgClient.class",
                "52F6F8D378B2F69D87ABC69E169349E49007D5915DE55E78787325A3AA265AD1"));
    }

    private static boolean supportsAmbientLayer(boolean haze, boolean game) {
        return game && haze
                && FabricLoader.getInstance().isModLoaded("atmospherics") && matches("atmospherics", "2.6.9",
                "com/beash/atmospherics/particle/AmbientMistParticle.class",
                "B4F9803E2F4A0CC4925AB0DDCD8C5F1D985268D045019E50F7C5E4D560DF53A1",
                "com/beash/atmospherics/particle/AmbientMistProfile.class",
                "2CFDC8EDB097D7DA484E05294EF23A55A2CBD4C1B37A48821EB42B0C5C0B70FF");
    }

    private static boolean supportsHaze(boolean haze, boolean ambient) {
        return ambient && haze && matches("atmospherics", "2.6.9",
                "com/beash/atmospherics/AtmosphericsClient.class",
                "A21979BED4988E05854B3FDC41253AB35ECBAE19BFFCD753E16B6AF1EF072F0A",
                "com/beash/atmospherics/config/FogConfig.class",
                "206588E719C56BD3BC4791924D510CB487199A95CEDE74107169406B6B1B22DF",
                "com/beash/atmospherics/particle/AirHazeRenderer.class",
                "DC0C158454EAE778D1E5A725B835482804B7AA955372161AF4E949587D2D82D8");
    }

    private static boolean supportsSodium(boolean terrain, boolean fade, boolean game) {
        return game && (terrain || fade) && matches("sodium", "0.9.4+mc26.4",
                "net/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer.class",
                "C2656775733E5A08A300126F2D84E610CC4EDD35E16A4746058B18841EC3F538",
                "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer.class",
                "4D91058B3A49067D55E3268ABE6F97D9C6DC2E350FDA811D9255B28666B53982",
                "net/caffeinemc/mods/sodium/client/render/chunk/shader/ShaderCompilationParameters.class",
                "1E684C2A360E41E1F387FA610E50CF7DECDA2F641785EF86D2D22DD0155517B2",
                "net/caffeinemc/mods/sodium/client/render/chunk/shader/SodiumTerrainPipelines.class",
                "E321A11DC3E9B0FC18E76D2EE9187280A9B8E105DC72ED9A5FCB31EE2E885137",
                "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class",
                "0F16663D97DB3EB5D6F99F0A9F358C01792EAC16479F3CA8167D9942D5CAF6DD",
                "net/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkMeshFormats.class",
                "5356997C910505DAF002DC72D203EF7BB2DF487BA7035DBE2DD2F0818A278F8C");
    }

    private static boolean supportsFade(boolean fade, boolean sodium, boolean nativeFade) {
        return sodium && fade && !nativeFade && FabricLoader.getInstance().isModLoaded("presentation-tweaks")
                && matches("presentation-tweaks", "1.0.0+mc26.4",
                "io/github/hiveko/presentationtweaks/Overlaps.class",
                "E533CE00C707D799FD8A3696E18B3C695548357A1068499A20F116AF369C8DB0",
                "io/github/hiveko/presentationtweaks/skyfade/SkyFade.class",
                "E8F22BECE67B4CC713C76B16C2FC4EC00521D1E4AF79F6B4F873D4500EA00715",
                "io/github/hiveko/presentationtweaks/skyfade/SkyFadeMixinPlugin.class",
                "3EFE0ED0A64AB13B489FF2DF7A6E08FC8A04730D47656F435190E1C3F7A8AD22",
                "io/github/hiveko/presentationtweaks/skyfade/SodiumCheck.class",
                "89CC69F9BC6D11ADA1528C88E1D1A26528B47F2CC7030F12D689C6DD33D2C05F",
                "io/github/hiveko/presentationtweaks/skyfade/TerrainFadePipeline.class",
                "448EACB22B5EA79E590CA8E9D5A342E55AC3280F135D23EB9850BC26939433C9",
                "io/github/hiveko/presentationtweaks/skyfade/mixin/TerrainPipelineMixin.class",
                "C5EF62802FD437D731D712D650A447EBD49F4221075634408643EA05BD8E4897");
    }

    private static boolean supportsFxaa(boolean fxaa, boolean game) {
        return game && fxaa && !PatchOwners.presentation("mixin/fxaa/FxaaPreloadMixin")
                && matches("minecraft", "26.4.1",
                "net/minecraft/client/renderer/PostChain.class",
                "17C7A6B2DBA784A5A2620288CF7B4C495BA207155EE4CBC8A7DD7162162E87EB",
                "net/minecraft/client/renderer/ShaderManager$Configs.class",
                "5E58D671EF02370EEAC702C58F265DC222AA70D7CDF3F7F4769C9DCBE841B6EA",
                "net/minecraft/client/renderer/ShaderManager$PostChainCache.class",
                "E77716D45CDF1815BCA919F034F8B64DAD04862557C854539D4ADED3D2CBD0B6",
                "net/minecraft/client/renderer/ShaderManager.class",
                "7F586DE5FD970805027ED637393F8ECC7D0C9A9C8CEC735FBC73332164835DBC")
                // Two builds of Presentation Tweaks 1.0.0 are accepted: the released one, and the experimental bloom
                // test build (presentation-tweaks, branch experimental/bloom, commit 82d52dd, 28 December 2026). Of
                // the four classes only Tweaks and FxaaPostEffect differ. With bloom off that build runs the same
                // FXAA chain as the released one; with bloom on it runs its own chain, which is not preloaded.
                && matchesEither("presentation-tweaks", "1.0.0+mc26.4", new String[] {
                "io/github/hiveko/presentationtweaks/Tweaks.class",
                "118FF5FE7E9F08A05A8D77605744CBD752C9E9549318504D25EE7A652EB1412A",
                "io/github/hiveko/presentationtweaks/fxaa/Fxaa.class",
                "B3E73BA75CC6280F45300BE47A5529A89E85DD7D3F9739FC6B8AB20278074C6E",
                "io/github/hiveko/presentationtweaks/fxaa/FxaaPostEffect.class",
                "7A145BCB7EE7C3C2903BCEC9B059555A4A9448478526A237FAB089D7A1E95B7F",
                "io/github/hiveko/presentationtweaks/fxaa/ShaderPacks.class",
                "ABD55AF78322D38C304C389981CB69F419AE7B0B6E8D49776B831ABAA4AA2CC7" }, new String[] {
                "io/github/hiveko/presentationtweaks/Tweaks.class",
                "D3E6BE301B3F664E665A30776A27E0997C57605ECB727B34F81B4E2B69F836DA",
                "io/github/hiveko/presentationtweaks/fxaa/Fxaa.class",
                "B3E73BA75CC6280F45300BE47A5529A89E85DD7D3F9739FC6B8AB20278074C6E",
                "io/github/hiveko/presentationtweaks/fxaa/FxaaPostEffect.class",
                "A56BB386905F7A0D9EA43675755029A9BCDE5A3AB66A53C87CE11099F32D415B",
                "io/github/hiveko/presentationtweaks/fxaa/ShaderPacks.class",
                "ABD55AF78322D38C304C389981CB69F419AE7B0B6E8D49776B831ABAA4AA2CC7" });
    }

    private static boolean supportsCamera(boolean camera, boolean game) {
        return game && camera && matches("minecraft", "26.4.1",
                "net/minecraft/client/SectionUpdateTracker.class",
                "E39F4D07E88E51C4971A5D47895D24614D8F8B460F79CBD1CEE8D699184FAA1B",
                "net/minecraft/client/SectionUpdateTracker$SectionDirtyState.class",
                "5419C3F32500D75670D4F62AB3C361E7C72ACE63DAED14EAC162AB62A724F27B",
                "net/minecraft/client/RotatingSectionStorage.class",
                "2FDD7BACB4898BFBAD8B7CE0FC8DC4DAC385FD7480BD2834EB75539C170BD94B",
                "net/minecraft/client/RotatingSectionStorage$Node.class",
                "4CEAF219202470EBACDF7AA1BB2F884E7EF5DC9B18A8B376AE46AF7B2F8048E5");
    }

    /**
     * As {@link #matches}, for a mod of which two builds with the same version are accepted. The second set is tried
     * first and without a warning; if it does not fit, the first is checked the usual way.
     */
    static boolean matchesEither(String id, String expected, String[] released, String[] testBuild) {
        var mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (mod != null && expected.equals(mod.getMetadata().getVersion().getFriendlyString())) {
            try {
                var digest = MessageDigest.getInstance("SHA-256");
                boolean fits = true;
                for (int i = 0; fits && i < testBuild.length; i += 2) {
                    var path = mod.findPath(testBuild[i]);
                    fits = path.isPresent() && HexFormat.of().formatHex(digest.digest(
                            Files.readAllBytes(path.get()))).equalsIgnoreCase(testBuild[i + 1]);
                }
                if (fits) {
                    LOG.info("Recognised the test build of {} {}.", id, expected);
                    return true;
                }
            } catch (IOException | NoSuchAlgorithmException | SecurityException e) {
                // fall through to the usual check, which reports it
            }
        }
        return matches(id, expected, released);
    }

    static boolean matches(String id, String expected, String... files) {
        var mod = FabricLoader.getInstance().getModContainer(id).orElse(null);
        if (mod == null || !expected.equals(mod.getMetadata().getVersion().getFriendlyString())) {
            LOG.warn("Skipping performance patch for {}. Expected {}.", id, expected);
            return false;
        }
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (int i = 0; i < files.length; i += 2) {
                var path = mod.findPath(files[i]);
                if (path.isEmpty() || !HexFormat.of().formatHex(digest.digest(
                        Files.readAllBytes(path.get()))).equalsIgnoreCase(files[i + 1])) {
                    LOG.warn("Skipping performance patch for {}. Unrecognized class {}.", id, files[i]);
                    return false;
                }
            }
            return true;
        } catch (IOException | NoSuchAlgorithmException | SecurityException e) {
            LOG.warn("Skipping " + id + " performance patch. Cannot verify class files.", e);
            return false;
        }
    }
}
