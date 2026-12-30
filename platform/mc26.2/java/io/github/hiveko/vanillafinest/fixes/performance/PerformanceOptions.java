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
 * <p>26.2 has the flight class preload, and two pilots that are off unless asked for: Sodium's terrain pipelines
 * ({@code performance.terrainPipelines=true}) and the FXAA post chain ({@code performance.fxaaPreload=true}). This
 * game version has no {@code RenderSystem.getCompiledPipelineNullable}; its device has {@code precompilePipeline},
 * which fills the cache a draw reads. Each pilot is bound to the exact files it was read against.
 */
public record PerformanceOptions(boolean flightClasses, boolean terrain, boolean floatPass, boolean fxaaPreload,
        boolean cameraSections) {
    private static final Logger LOG = LoggerFactory.getLogger("Modpack Patches");

    static boolean flag(String name, boolean fallback) {
        return Boolean.parseBoolean(FixesSettings.get("performance." + name, Boolean.toString(fallback)).trim());
    }

    public static final PerformanceOptions ACTIVE = read();

    boolean preload() {
        return flightClasses || terrain || fxaaPreload;
    }

    private static PerformanceOptions read() {
        // The class the preloads hook: all three run at the end of Minecraft.onResourceLoadFinished.
        boolean game = matches("minecraft", "26.2",
                "net/minecraft/client/Minecraft.class",
                "9684F0E0874BC61AD47DD242C1F18482810A51DFA65A48FC27D129FBC69D31BB");
        boolean flight = game && flag("flightClasses", true);
        boolean camera = flag("cameraSections", true);
        camera = supportsCamera(camera);
        // The two pilots. Off by default: they are measured before they are switched on for everyone.
        boolean terrain = flag("terrainPipelines", false);
        boolean fxaa = flag("fxaaPreload", false);
        boolean device = supportsPipelineDevice(game, terrain, fxaa);
        // The terrain preload uses Sodium's own ShaderChunkRenderer.compileProgram, so the pipelines are the objects
        // the world then draws with. These are the classes on that path, and the one that opens the terrain pass.
        boolean sodium = supportsSodium(terrain, device);
        // Iris makes createShader read the compact vertex format whatever the renderer's own is, and replaces
        // ChunkMeshFormats.getCurrent. Only this version was read. Under a shader pack nothing is warmed at all.
        if (sodium && FabricLoader.getInstance().isModLoaded("iris")) {
            sodium = matches("iris", "1.11.2+mc26.2",
                    "net/irisshaders/iris/compat/sodium/mixin/MixinShaderChunkRenderer.class",
                    "0F06C5CE42BBF22DEA0F762110B3069B8339F8ACE204020F568A0BF4862C5F50",
                    "net/irisshaders/iris/compat/sodium/mixin/MixinChunkMeshFormats.class",
                    "67219CD704B3437F4ADFB676B390EDA1A2FAB1B8E4EF47238E2A2FCA3A0D913A",
                    "net/irisshaders/iris/Iris.class",
                    "7FE43D14B446FFF2B09F56E8F75433704C8D4223A505C9B805C328F95A679633");
        }
        // Presentation Tweaks rewrites the terrain fragment shader as the game hands it out and widens the first bind
        // group when Sodium's class loads, both without looking at any setting, so a pipeline compiled at load is the
        // one a world compiles. Use hashes for older jars without the shared-terrain declaration.
        if (sodium && FabricLoader.getInstance().isModLoaded("presentation-tweaks")
                && !PatchOwners.sharedTerrain()) {
            sodium = matches("presentation-tweaks", "1.0.0+mc26.2",
                    "io/github/hiveko/presentationtweaks/skyfade/ShaderPatch.class",
                    "C7093ED23F4E183BA9A23132BF9D8884C670321DF055F4CB7A37E2F874FA8B8E",
                    "io/github/hiveko/presentationtweaks/skyfade/mixin/ShaderChunkRendererMixin.class",
                    "F9B5CE901CCDD323BFE887455CB64E8C5C213131DF0FFAD26BBCBDB5AE4B6184",
                    "io/github/hiveko/presentationtweaks/skyfade/mixin/ShaderManagerMixin.class",
                    "813DCF95F984AB5733FA0A4DEC23FB92AB49D7A05D6AD013465F12CFD5A53807");
        }
        // CBBG swaps the pipeline when a pass binds it, on Vulkan only (RenderPassMixin -> render.d.a). The preload
        // asks that same method with the main target's attachment, so these are the classes on that path.
        boolean cbbg = supportsCbbg(sodium);
        fxaa = supportsFxaa(fxaa, device);
        return new PerformanceOptions(flight, sodium, cbbg, fxaa, camera);
    }

    private static boolean supportsCamera(boolean camera) {
        return camera && matches("minecraft", "26.2",
                "net/minecraft/client/SectionUpdateTracker.class",
                "E39F4D07E88E51C4971A5D47895D24614D8F8B460F79CBD1CEE8D699184FAA1B",
                "net/minecraft/client/SectionUpdateTracker$SectionDirtyState.class",
                "6A22A7DF4DE8105A143C5FEEF5F2FFA2B12CA73CC5E72E4D184044C69CEB920E",
                "net/minecraft/client/RotatingSectionStorage.class",
                "2FDD7BACB4898BFBAD8B7CE0FC8DC4DAC385FD7480BD2834EB75539C170BD94B",
                "net/minecraft/client/RotatingSectionStorage$Node.class",
                "4CEAF219202470EBACDF7AA1BB2F884E7EF5DC9B18A8B376AE46AF7B2F8048E5");
    }

    private static boolean supportsPipelineDevice(boolean game, boolean terrain, boolean fxaa) {
        return game && (terrain || fxaa) && matches("minecraft", "26.2",
                "com/mojang/blaze3d/systems/RenderSystem.class",
                "9ADCD205458A50D4F19842617155934882054FA1B1F7A918001D2B7AE191F24B",
                "com/mojang/blaze3d/systems/GpuDevice.class",
                "7CAB46F6CFE30F94743843BE2648769E1C03132D540B9F728E396905BAC2D35C",
                "com/mojang/blaze3d/vulkan/VulkanDevice.class",
                "16A00A8F5BD31D4148C5835F950B5AFD2F9835A0EA3EFAED9C6DAE3BF94EB23E",
                "com/mojang/blaze3d/opengl/GlDevice.class",
                "D97DA00D63B286BC02CFCC6E33494CB523DF14722BB6F513D82E37A786AE0C5C",
                "com/mojang/blaze3d/pipeline/RenderPipeline.class",
                "876E36DEBEB0F9E63015D73E79D84D3F1226FEEFD1035E1CD206A34E36716B45",
                "net/minecraft/client/renderer/GameRenderer.class",
                "3F7D3F5240FDD075D8698A836B60652F7FABE98E1CEA93673C04164B5B78AE9B");
    }

    private static boolean supportsSodium(boolean terrain, boolean device) {
        return device && terrain && matches("sodium", "0.9.1+mc26.2",
                "net/caffeinemc/mods/sodium/client/render/chunk/ChunkRenderer.class",
                "3B0388B550BB64C88E070A68216BEF1384D87AA51800F7BAAB7C2992CEFA6B17",
                "net/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer.class",
                "0488FED4E8C51431266EDE394C2E02F3DDD867719D5FA02BAC92577609E119B4",
                "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer.class",
                "CAA9E3CA49377E601A074D25DA47E450D4458CA26A0AD2D9190312C87B1F1ECD",
                "net/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager.class",
                "9649FDB9C0BC85FF87F49365E4EE2D7008FF80FEF58E49A3D7505AB46D4E178C",
                "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses.class",
                "EF15A2659868E3AD10AA4E409DA5FC8DF83C8F1E96D9E987B8FD448FD5C8F026",
                "net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass.class",
                "5892272691D251D12B54A1AC824389F894BC56CAC92062247837873C39056654",
                "net/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkMeshFormats.class",
                "5356997C910505DAF002DC72D203EF7BB2DF487BA7035DBE2DD2F0818A278F8C");
    }

    private static boolean supportsCbbg(boolean sodium) {
        return sodium && FabricLoader.getInstance().isModLoaded("cbbg")
                && matches("minecraft", "26.2",
                "com/mojang/blaze3d/systems/RenderPass.class",
                "957BD8A79B926D5ABE82212657A6799EC1D2266958F54BC815BF7EEF5E9C3202",
                "com/mojang/blaze3d/systems/RenderPassDescriptor$Attachment.class",
                "CC8CBC7B13E72734EA1118A46BB133C8B940632F30BE0E37D7D210995ADB5702",
                "com/mojang/blaze3d/pipeline/RenderTarget.class",
                "291FC70ABFAD593EE306553DCEDBD562400963CD8EDD1DEA9DEEB8AD30679C57")
                && matches("cbbg", "1.5.0+mc26.2-fabric",
                "com/qb20nh/cbbg/CbbgClient.class",
                "E837D250343E222434776477A007DB72E9CD84F07669D1505462415EB1DA735F",
                "com/qb20nh/cbbg/mixin/RenderPassMixin.class",
                "B45205F3DB15A0C08144DC02FCE0684E9F3E7A0FD53CFBB0390654D74CC360E9",
                "com/qb20nh/cbbg/render/d.class",
                "6D2AC2FB12C240D76B22B612C43D86C209701D2609811AFB64D5B09E35C2315D",
                "com/qb20nh/cbbg/render/d$a.class",
                "3B77CAB0C7AAEBAB54D48D4616274EA2A3D69157DCCAF3080590A17C50934930",
                "com/qb20nh/cbbg/render/g.class",
                "8673206593BFB087A1CECBF9A21EF5505459DA382568001FF4826C5C7F509705");
    }

    private static boolean supportsFxaa(boolean fxaa, boolean device) {
        return device && fxaa && FabricLoader.getInstance().isModLoaded("presentation-tweaks")
                && matches("minecraft", "26.2",
                "net/minecraft/client/renderer/PostChain.class",
                "B549A26D92FB41CB100D83755D68522675889EF0D314C3BF6F038FCA587C3893",
                "net/minecraft/client/renderer/ShaderManager$Configs.class",
                "A9ADCC94543110F0A3868FD58C88F216166E8860DC13C3F51310937991A6FCC6",
                "net/minecraft/client/renderer/ShaderManager$CompilationCache.class",
                "5913F7EA7CAE3214496418D0C954174A259CA33D844FC6BF66005A0B63B6D7C7",
                "net/minecraft/client/renderer/ShaderManager.class",
                "7BC872B04CF9AD1A47EB82603C94BDB22B991B950A46E757A320837011E0103F")
                && matches("presentation-tweaks", "1.0.0+mc26.2",
                "io/github/hiveko/presentationtweaks/Tweaks.class",
                "118FF5FE7E9F08A05A8D77605744CBD752C9E9549318504D25EE7A652EB1412A",
                "io/github/hiveko/presentationtweaks/fxaa/Fxaa.class",
                "B3E73BA75CC6280F45300BE47A5529A89E85DD7D3F9739FC6B8AB20278074C6E",
                "io/github/hiveko/presentationtweaks/fxaa/FxaaGame.class",
                "9AB814DCB58668BC6D288259C2787B80302E299D03415FE18734F81FFE460F80",
                "io/github/hiveko/presentationtweaks/fxaa/FxaaPostEffect.class",
                "7A145BCB7EE7C3C2903BCEC9B059555A4A9448478526A237FAB089D7A1E95B7F",
                "io/github/hiveko/presentationtweaks/fxaa/ShaderPacks.class",
                "ABD55AF78322D38C304C389981CB69F419AE7B0B6E8D49776B831ABAA4AA2CC7");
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
