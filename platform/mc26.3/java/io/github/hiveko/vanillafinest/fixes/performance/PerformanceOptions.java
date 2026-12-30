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

/**
 * Checked at mixin selection. No optional library classes in the selection path.
 *
 * <p>26.3 prepares flight classes, Sodium terrain, FXAA and optional CBBG float variants. Sky Fade has no
 * pipelines of its own here (Presentation Tweaks rewrites the terrain shader itself, so the terrain preload covers it),
 * and the 26.4.1 air haze hook has no class to hold on to here. Atmospherics for 26.3 does have a haze pipeline, built
 * when its mist particle class loads. This pass never forces that registration.
 */
public record PerformanceOptions(boolean flightClasses, boolean terrain, boolean floatPass,
        boolean fxaaPreload, boolean cameraSections, boolean cbbgAll) {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");

    static boolean flag(String name, boolean fallback) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, Boolean.toString(fallback)).trim());
    }

    public static final PerformanceOptions ACTIVE = read();

    boolean preload() {
        return flightClasses || terrain || fxaaPreload || cbbgAll;
    }

    private static PerformanceOptions read() {
        boolean flight = flag("flightClasses", true);
        boolean terrain = flag("terrainPipelines", true);
        boolean fxaa = flag("fxaaPreload", true);
        boolean camera = flag("cameraSections", true);
        boolean game = matches("minecraft", "26.3",
                "net/minecraft/client/Minecraft.class",
                "6620185007EB572E953C5FDAD1E6E369B75B058B9DCD9A0BDA9F8BC3F212C9D6",
                "com/mojang/blaze3d/systems/RenderSystem.class",
                "0491C40E733A9BEA6757346738B0FDC8BB0F99E5A546907EABA4825FBFAB106F",
                "com/mojang/blaze3d/pipeline/PipelineCache.class",
                "AEB03F6ADEA2FC22955BC9BC00B97B74B87F7893481718CF1528780A8284F652",
                "com/mojang/renderpearl/api/pipeline/RenderPipeline.class",
                "E44E0514FD881E360666A30C6338DF2BB47E8EB88810379549207F6A42383C3F");
        // The same bytecode check as the other Sodium patches. The terrain preload uses Sodium's own
        // ShaderChunkRenderer.compileProgram, so the pipelines are the objects the world then draws with.
        boolean sodium = supportsSodium(terrain, game);
        // Iris reads the vertex format through its own redirect in createShader. Only this version was read.
        if (sodium && FabricLoader.getInstance().isModLoaded("iris")) {
            sodium = matches("iris", "1.11.7+mc26.3",
                    "net/irisshaders/iris/compat/sodium/mixin/MixinShaderChunkRenderer.class",
                    "18D5E3DA2D58D9AF72E34AA08FAE62961FEB5814777CF0F9F05F7EE1C2B655FE");
        }
        // Presentation Tweaks rewrites the terrain fragment shader and widens the first bind group, both without
        // looking at any setting. The declaration covers the base terrain programs. Presentation Tweaks
        // separately prepares bloom variants for marked frames. Keep the hashes for older jars.
        if (sodium && FabricLoader.getInstance().isModLoaded("presentation-tweaks")
                && !PatchOwners.sharedTerrain()) {
            sodium = matches("presentation-tweaks", "1.0.0+mc26.3",
                    "io/github/hiveko/presentationtweaks/skyfade/ShaderPatch.class",
                    "C7093ED23F4E183BA9A23132BF9D8884C670321DF055F4CB7A37E2F874FA8B8E",
                    "io/github/hiveko/presentationtweaks/skyfade/mixin/ShaderChunkRendererMixin.class",
                    "AFD9A0CE66DF88359F7030A15BB8E71BABDADBE3808A7C449CEDDA3E29D489C8",
                    "io/github/hiveko/presentationtweaks/skyfade/mixin/ShaderManagerConfigsMixin.class",
                    "7931D3A8660D070B6749A56AF76EAC430F0FE9F3F925600C6FC1E44CD14B3B2B");
        }
        // CBBG swaps in a float variant when a pass binds a pipeline (FrontendRenderPassMixin -> render.e.a).
        // The preload asks that same method, so these are the classes on that path.
        // The bulk pass works independently of Sodium. Only the terrain pass depends on Sodium.
        boolean all = flag("cbbgAll", false) && !legacyExtra();
        boolean cbbg = supportsCbbg(game, sodium, all);
        fxaa = supportsFxaa(fxaa, game);
        camera = supportsCamera(camera);
        return new PerformanceOptions(game && flight, sodium, sodium && cbbg, fxaa, camera, all && cbbg);
    }

    private static boolean supportsSodium(boolean terrain, boolean game) {
        return game && terrain && matches("sodium", "0.9.3-beta.1+mc26.3",
                "net/caffeinemc/mods/sodium/client/render/chunk/ChunkRenderer.class",
                "442213E7B32D2F7D6AE109C6BCD102C289D90B5A230CABA009F1C3007CE240CB",
                "net/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer.class",
                "E83545A59EDE6438A5FB9E6F2615FF7BDEA505B8ACFBD3BBF1D34E2303134B55",
                "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer.class",
                "D8F347E89B4B35EB30418AE5D6227703E8C87446C58EF1483D31AD5787E907B0",
                "net/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager.class",
                "E6649305507D88355B694A673FCD2BC200444DC166B774BA4A65AAFA1F9440CC",
                "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class",
                "0F16663D97DB3EB5D6F99F0A9F358C01792EAC16479F3CA8167D9942D5CAF6DD",
                "net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass.class",
                "9711D563D3C57A4F15F7895B649A3E98158D9ABCA2C2DB9946474F0F02320583",
                "net/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkMeshFormats.class",
                "5356997C910505DAF002DC72D203EF7BB2DF487BA7035DBE2DD2F0818A278F8C");
    }

    private static boolean supportsCbbg(boolean game, boolean sodium, boolean all) {
        return game && (sodium || all) && FabricLoader.getInstance().isModLoaded("cbbg")
                && matches("minecraft", "26.3",
                "com/mojang/renderpearl/api/commands/RenderPassDescriptor$Attachment.class",
                "7C0FD7A6CCB29F64A59F68B7EFB7AE721BE49E4EE3E3FD5FE3E141862B09730C",
                "com/mojang/blaze3d/pipeline/RenderTarget.class",
                "1D0221DE044C6F305348407BDC088716DDDFE8DC86A7F0B0B0D205E9700E84D9")
                && matches("cbbg", "1.5.0+mc26.3-fabric",
                "com/qb20nh/cbbg/CbbgClient.class",
                "08C22FB0E67C17CBEA29212904748ADF2EE30FD07B8794749F6E84AA2D0E45A1",
                "com/qb20nh/cbbg/mixin/PipelineCacheMixin.class",
                "D857FD5AD6D039D3EF1DB28A58CFAC759AF7FC4B5BF6BF755202BEBF08D18245",
                "com/qb20nh/cbbg/mixin/FrontendRenderPassMixin.class",
                "76B2399F7D31B980B38B3403B0B5F0E95D6C0A2F6BB183533CAF9B2D5CF64DC8",
                "com/qb20nh/cbbg/render/e.class",
                "A73371A7BD6D6A5606624A83C94EF9F6352F184B91DB17F1ABAEF5E8CC894975",
                "com/qb20nh/cbbg/render/e$a.class",
                "84F3C215070C9BF4BF5C8CE3714A8C43B0AB1010293AF4AFCF2639D67AF85172",
                "com/qb20nh/cbbg/render/k.class",
                "65BFFFA54696384D8E325A1385176B9E032D410B638B7E2F0A1354C48593F260");
    }

    private static boolean supportsFxaa(boolean fxaa, boolean game) {
        return game && fxaa && !PatchOwners.presentation("mixin/fxaa/FxaaPreloadMixin")
                && FabricLoader.getInstance().isModLoaded("presentation-tweaks")
                && matches("minecraft", "26.3",
                "net/minecraft/client/renderer/PostChain.class",
                "7827EEF60356243AFCAEFAF3CAFD3CAF07663E76D8336440288F3C43B592937D",
                "net/minecraft/client/renderer/ShaderManager$Configs.class",
                "D9FB7E9146447E37C384CEC259424C033292A2BA02636AFF49738601575C4E5C",
                "net/minecraft/client/renderer/ShaderManager$PostChainCache.class",
                "D85EBDB23AE2336C6505D11FA27C412BC9CFA694C20BF8FB69752E91CCCED3ED",
                "net/minecraft/client/renderer/ShaderManager.class",
                "2C833593E9BBED0CCCF0CA87D7164749B53E50946FB724C800116301E37581DB")
                // Two builds of Presentation Tweaks 1.0.0 are accepted: the released one, and the experimental bloom
                // test build (presentation-tweaks, branch experimental/bloom, commit 82d52dd, 28 December 2026). Of
                // the four classes only Tweaks and FxaaPostEffect differ. With bloom off that build runs the same
                // FXAA chain as the released one; with bloom on it runs its own chain, which is not preloaded.
                && matchesEither("presentation-tweaks", "1.0.0+mc26.3", new String[] {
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

    private static boolean supportsCamera(boolean camera) {
        return camera && matches("minecraft", "26.3",
                "net/minecraft/client/SectionUpdateTracker.class",
                "E39F4D07E88E51C4971A5D47895D24614D8F8B460F79CBD1CEE8D699184FAA1B",
                "net/minecraft/client/SectionUpdateTracker$SectionDirtyState.class",
                "5419C3F32500D75670D4F62AB3C361E7C72ACE63DAED14EAC162AB62A724F27B",
                "net/minecraft/client/RotatingSectionStorage.class",
                "2FDD7BACB4898BFBAD8B7CE0FC8DC4DAC385FD7480BD2834EB75539C170BD94B",
                "net/minecraft/client/RotatingSectionStorage$Node.class",
                "4CEAF219202470EBACDF7AA1BB2F884E7EF5DC9B18A8B376AE46AF7B2F8048E5");
    }

    // Earlier Extra jars contain both the ingestion hook and the full cache scan.
    static boolean legacyExtra() {
        return FabricLoader.getInstance().getModContainer("vf_frame_trials_extra")
                .map(mod -> mod.findPath("io/github/hiveko/frametrials/mixin/VoxelIngestMixin.class").isPresent())
                .orElse(false);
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
