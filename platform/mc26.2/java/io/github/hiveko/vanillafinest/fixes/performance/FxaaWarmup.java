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

/**
 * A pilot: {@code performance.fxaaPreload} is off by default on 26.2.
 *
 * <p>26.2 keeps its post chains in {@code ShaderManager.compilationCache}. Loading a chain there compiles each pass's
 * pipeline ({@code PostChain.createPass} calls {@code precompilePipeline} and refuses an invalid one), so a loaded
 * chain is a compiled one. The pass writes Presentation Tweaks' own 8-bit result target, which CBBG leaves alone, so
 * there is no float variant of this pipeline.
 */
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
        var cache = field(manager, "compilationCache");
        if (cache == null || !cache.getClass().getName().equals(
                "net.minecraft.client.renderer.ShaderManager$CompilationCache")
                || (boolean) field(cache, "triggeredRecovery")) return;
        if (((Map<?, ?>) field(cache, "postChains")).containsKey(EFFECT)) {
            log.info("FXAA preload skipped, chain already resolved");
            return;
        }
        if (!((Map<?, ?>) field(field(cache, "configs"), "postChains")).containsKey(EFFECT)
                || !original(mc, "presentation-tweaks:post_effect/fxaa.json",
                        "3F3AEA731F3319570ED77016B889AF64E07FB38C1D8EB92751D55557F4C8A941")
                || !original(mc, "presentation-tweaks:shaders/post/fxaa.fsh",
                        "2C6C80516DDA062430C1A4070C630E166A7B008BA3543F152AB238A36E5CAA45")
                // The effect's vertex shader is the game's screenquad, which imports nothing.
                || !original(mc, "minecraft:shaders/core/screenquad.vsh",
                        "C4A7088B7FB8FE75793F9499597426EE32B989C3E972F221FC9E9C8A6CC0A55E")) {
            log.info("FXAA preload skipped, missing or different resource");
            return;
        }

        // The public wrapper caches failures and initiates resource recovery. The cache's
        // loader inserts only after load returns. The game owns the chain and all its passes.
        var load = cache.getClass().getDeclaredMethod("getOrLoadPostChain", Identifier.class, Set.class);
        if (!load.trySetAccessible() || field(manager, "compilationCache") != cache) return;
        long start = System.nanoTime();
        Object result = load.invoke(cache, EFFECT, TARGETS);
        log.info("Warm FXAA loaded={} chain={} us={}", result instanceof PostChain,
                System.identityHashCode(result), (System.nanoTime() - start) / 1000);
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
