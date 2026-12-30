package io.github.hiveko.vanillafinest.fixes.atmospherics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.minecraft.server.packs.PackType.CLIENT_RESOURCES;

/** Requires the 26.3 client resources on the system classpath. */
public final class MistShaderTest {
    private static final String MOD = "modpack-patches";
    private static final Identifier MIST = Identifier.fromNamespaceAndPath(MOD, "shaders/core/additive_particle.fsh");
    // SHA-256 of the removed file at 564cace, including comments and LF line endings.
    private static final String EXPECTED = "7a911d3b4aec267f93b85edf9a302c332e111dbc439b3558de7e089490d888f2";

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static PackResources pack(String id, Path root) {
        return new PathPackResources(new PackLocationInfo(id, Component.literal(id), PackSource.BUILT_IN, Optional.empty()), root);
    }

    private static void verify(byte[] bytes) throws Exception {
        check(EXPECTED.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))), "shader bytes");
    }

    private static void verify(Resource resource) throws Exception {
        check(resource.sourcePackId().equals(MOD), "pack identity");
        try (var stream = resource.open()) {
            verify(stream.readAllBytes());
        }
    }

    @org.junit.jupiter.api.Test
    void regression(@org.junit.jupiter.api.io.TempDir Path scratch) throws Exception {
        main(new String[]{scratch.toString()});
    }

    public static void main(String[] args) throws Exception {
        String path = "assets/minecraft/shaders/core/particle.fsh";
        byte[] source;
        try (var stream = ClassLoader.getSystemResourceAsStream(path)) {
            source = stream.readAllBytes();
        }
        verify(MistShaderPack.derive(source));
        String text = new String(source, UTF_8).replace("\r\n", "\n");
        verify(MistShaderPack.derive(text.replace("\n", "\r\n").getBytes(UTF_8)));
        for (String bad : new String[] {"", text.replace("discard;", ""), text.replace("discard;", "discard; discard;"), text + "// changed"}) {
            try {
                MistShaderPack.derive(bad.getBytes(UTF_8));
                throw new AssertionError("accepted unknown shader");
            } catch (IOException expected) {
                // Refuse to patch other sources.
            }
        }

        Path root = Files.createTempDirectory(Path.of(args[0]), "mist-");
        Path vanillaFile = root.resolve("vanilla").resolve(path);
        Path marker = root.resolve("base/assets/" + MOD + "/lang/en_us.json");
        Path override = root.resolve("higher/assets/" + MOD + "/" + MIST.getPath());
        Files.createDirectories(marker.getParent());
        Files.writeString(marker, "{}");
        var vanilla = pack("vanilla", root.resolve("vanilla"));
        var base = pack(MOD, root.resolve("base"));
        check(MistShaderPack.attach(base, vanilla) == base, "missing at startup");

        Files.createDirectories(vanillaFile.getParent());
        Files.write(vanillaFile, source);
        var wrapped = MistShaderPack.attach(base, vanilla);
        check(wrapped != base, "attached");
        check(wrapped.getResource(PackType.SERVER_DATA, MIST) == null, "client only");
        check(wrapped.getResource(CLIENT_RESOURCES, Identifier.withDefaultNamespace("shaders/core/particle.fsh")) == null,
                "no replacement in the Minecraft namespace");
        check(java.util.Arrays.equals(source, Files.readAllBytes(vanillaFile)), "original unchanged");

        var manager = new FallbackResourceManager(CLIENT_RESOURCES, MOD);
        manager.push(wrapped);
        var direct = manager.getResource(MIST).orElseThrow();
        verify(direct);
        verify(direct);
        check(manager.getResource(Identifier.fromNamespaceAndPath(MOD, "lang/en_us.json")).isPresent(), "base resources");
        verify(manager.listResources("shaders", id -> true).get(MIST));
        verify(manager.listResources("shaders/core", id -> true).get(MIST));
        check(!manager.listResources("shaders/co", id -> true).containsKey(MIST), "directory boundary");

        Files.createDirectories(override.getParent());
        Files.writeString(override, "override");
        manager.push(pack("higher", root.resolve("higher")));
        check(manager.getResource(MIST).orElseThrow().readAllAsString().trim().equals("override"), "direct override");
        check(manager.listResources("shaders", id -> true).get(MIST).sourcePackId().equals("higher"), "listed override");
        var stack = manager.getResourceStack(MIST);
        check(stack.size() == 2, "one entry per pack");
        verify(stack.getFirst());

        Files.writeString(vanillaFile, "unknown");
        var reload = new FallbackResourceManager(CLIENT_RESOURCES, MOD);
        reload.push(MistShaderPack.attach(base, vanilla));
        verify(reload.getResource(MIST).orElseThrow());
        System.out.println("Mist shader checks passed");
    }
}
