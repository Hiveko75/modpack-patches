package io.github.hiveko.vanillafinest.fixes.atmospherics;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.google.common.hash.Hashing;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.OverlayedPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.minecraft.server.packs.PackType.CLIENT_RESOURCES;

/** One virtual file at the mod's normal pack priority. Ordinary particles and higher packs are untouched. */
public final class MistShaderPack extends OverlayedPackResources {
    static final String SHADER = "core/additive_particle";
    static final String FILE = "shaders/" + SHADER + ".fsh";
    private static final Identifier ORIGINAL = Identifier.withDefaultNamespace("shaders/core/particle.fsh");
    private static final String VANILLA_26_3 = "8a5bfb706fea404b739edb982bd3eeabbd7d64fd2c75987f0ef5021d16f1ee1c";

    // A registered pipeline becomes required on the next reload. A failed re-read must not orphan it.
    private static byte[] lastGood;
    private final Identifier resourceId;
    private final IoSupplier<InputStream> shaderSource;

    private MistShaderPack(PackResources base, byte[] bytes) {
        super(base, List.of());
        resourceId = Identifier.fromNamespaceAndPath(base.packId(), FILE);
        shaderSource = () -> new ByteArrayInputStream(bytes);
    }

    /** Read the built-in pack directly, never a resource pack's replacement for minecraft:core/particle. */
    public static synchronized PackResources attach(PackResources base, PackResources vanilla) {
        try {
            IoSupplier<InputStream> source = vanilla.getResource(CLIENT_RESOURCES, ORIGINAL);
            if (source == null) throw new IOException("Missing " + ORIGINAL);
            try (InputStream stream = source.get()) {
                lastGood = derive(stream.readAllBytes());
            }
        } catch (IOException | RuntimeException e) {
            System.getLogger("Modpack Patches").log(System.Logger.Level.WARNING,
                    "Atmospherics AirHaze: could not prepare the mist shader. " + (lastGood == null
                            ? "Using standard particle transparency." : "Keeping the last verified shader."), e);
        }
        return lastGood == null ? base : new MistShaderPack(base, lastGood);
    }

    static byte[] derive(byte[] bytes) throws IOException {
        String source = new String(bytes, UTF_8).replace("\r\n", "\n");
        if (!VANILLA_26_3.equals(Hashing.sha256().hashString(source, UTF_8).toString()))
            throw new IOException("Unrecognised Minecraft 26.3 particle shader");

        // The verified source has exactly one three-line alpha test around discard.
        List<String> lines = new ArrayList<>(source.lines().toList());
        int discard = lines.indexOf("        discard;");
        lines.subList(discard - 1, discard + 2).clear();
        // Keep the original mod's comments and line numbers. All OIT stages see the same source as before.
        lines.addAll(3, List.of(
                "// Minecraft 26.3's core/particle.fsh without the alpha cutoff, like Atmospherics' particle_no_cutoff,",
                "// for the Improved Transparency (OIT) pipelines of Atmospherics' AirHaze particles (Modpack Patches).",
                ""));
        return (String.join("\n", lines) + "\n").getBytes(UTF_8);
    }

    // ShaderManager lists resources. Polytone's retry instead opens the first resource in the stack.
    @Override
    public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
        super.listResources(type, namespace, directory, output);
        if (type == CLIENT_RESOURCES && resourceId.getNamespace().equals(namespace)
                && (directory.isEmpty() || FILE.startsWith(directory + "/"))) {
            output.accept(resourceId, shaderSource);
        }
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        return type == CLIENT_RESOURCES && resourceId.equals(id) ? shaderSource : super.getResource(type, id);
    }
}
