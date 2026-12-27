package io.github.hiveko.vanillafinest.fixes.performance;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

final class FxaaWarmup {
    private static final Identifier EFFECT = Identifier.parse("presentation-tweaks:fxaa");
    private static final Set<Identifier> TARGETS = Set.of(PostChain.MAIN_TARGET_ID,
            Identifier.parse("presentation-tweaks:fxaa_result"));

    private FxaaWarmup() {}

    static void run(Minecraft mc) throws ReflectiveOperationException, IOException {
        var log = LoggerFactory.getLogger("Modpack Patches");
        var fxaa = Class.forName("io.github.hiveko.presentationtweaks.fxaa.Fxaa");
        if ((int) fxaa.getMethod("levelToDraw").invoke(null) <= 0) {
            log.info("FXAA preload skipped, effect inactive");
            return;
        }
        var manager = mc.getShaderManager();
        var cache = field(manager, "postChains");
        if (cache == null || !cache.getClass().getName().equals(
                "net.minecraft.client.renderer.ShaderManager$PostChainCache")
                || (boolean) field(cache, "triggeredRecovery")) return;
        if (((Map<?, ?>) field(cache, "postChains")).containsKey(EFFECT)) {
            log.info("FXAA preload skipped, chain already resolved");
            return;
        }
        if (!((Map<?, ?>) field(field(cache, "configs"), "postChains")).containsKey(EFFECT)
                || !original(mc, "presentation-tweaks:post_effect/fxaa.json",
                        "3F3AEA731F3319570ED77016B889AF64E07FB38C1D8EB92751D55557F4C8A941")
                || !original(mc, "presentation-tweaks:shaders/post/fxaa.fsh",
                        "6F1A324F17382891C0E1F524F06E1B4CD16B3A45AECB77A1FA5859549C7C9CCE")
                // 26.3: the effect's vertex shader is the game's screenquad, which imports nothing.
                || !original(mc, "minecraft:shaders/core/screenquad.vsh",
                        "B47FF78239A84617B6B90246F9D6164516D492B7E3ABBE391B02221B41AEE68C")) {
            log.info("FXAA preload skipped, missing or different resource");
            return;
        }

        // The public wrapper caches failures and initiates resource recovery. The cache's
        // loader inserts only after load returns. The game owns the chain and all its passes.
        var load = cache.getClass().getDeclaredMethod("getOrLoadPostChain", Identifier.class, Set.class);
        if (!load.trySetAccessible() || field(manager, "postChains") != cache) return;
        long start = System.nanoTime();
        Object result = load.invoke(cache, EFFECT, TARGETS);
        log.info("Warm FXAA loaded={} us={}", result instanceof PostChain, (System.nanoTime() - start) / 1000);
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        var f = owner.getClass().getDeclaredField(name);
        if (!f.trySetAccessible()) throw new IllegalAccessException(name);
        return f.get(owner);
    }

    private static boolean original(Minecraft mc, String id, String expected) throws IOException {
        var resource = mc.getResourceManager().getResource(Identifier.parse(id)).orElse(null);
        if (resource == null) return false;
        try (var stream = resource.open()) {
            var bytes = stream.readNBytes(65537);
            return bytes.length <= 65536 && expected.equalsIgnoreCase(
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        } catch (NoSuchAlgorithmException unavailable) {
            return false;
        }
    }
}
