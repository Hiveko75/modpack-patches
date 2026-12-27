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
                        "66FE1E5E7F5049B61C03FF7377C146E22618F381F725A683DCE1C16D6FF419A5")
                || !original(mc, "presentation-tweaks:shaders/post/fxaa.fsh",
                        "6F1A324F17382891C0E1F524F06E1B4CD16B3A45AECB77A1FA5859549C7C9CCE")
                || !original(mc, "minecraft:shaders/core/screentriangle.vsh",
                        "23D366E24C43A574A27EC423A7CE4AA69652D8B05BB25089E3594A1C73E9E8D8")
                || !original(mc, "minecraft:shaders/include/fullscreen_triangle.glsl",
                        "965C357D07E11AEAE979FE1CC6395CA1D47CAE40489F49AE23B02E2C6EDDE25F")) {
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
