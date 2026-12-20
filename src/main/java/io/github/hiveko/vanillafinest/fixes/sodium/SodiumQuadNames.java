package io.github.hiveko.vanillafinest.fixes.sodium;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Whether the installed Sodium still has the old names of its quad getters.
 *
 * <p>Sodium 0.9.3-beta.1 calls them {@code getX}, {@code getY}, {@code getZ}, {@code getTexU} and
 * {@code getTexV} ({@code QuadViewImpl}); later builds of 0.9.3 call the same methods
 * {@code sodium$getX} and so on. All of them report the version number 0.9.3, so the module list
 * cannot tell them apart. This looks at the class file itself, as a file: nothing is loaded.
 *
 * <p>Uses no game or Sodium classes, so the mixin plugin can call it before mixins are applied.
 */
public final class SodiumQuadNames {
    private static final String CLASS_FILE = "net/caffeinemc/mods/sodium/client/render/model/QuadViewImpl.class";
    private static Boolean oldNamesOnly;

    private SodiumQuadNames() {}

    /** True when {@code QuadViewImpl} has {@code getX} and no {@code sodium$getX}. */
    public static synchronized boolean oldNamesOnly() {
        if (oldNamesOnly == null) {
            boolean result = false;
            try (InputStream in = SodiumQuadNames.class.getClassLoader().getResourceAsStream(CLASS_FILE)) {
                if (in != null) {
                    byte[] bytes = in.readAllBytes();
                    // method names are stored as length-prefixed text in the class file
                    result = hasName(bytes, "getX") && !hasName(bytes, "sodium$getX");
                }
            } catch (IOException e) {
                // not readable: leave the module off
            }
            oldNamesOnly = result;
        }
        return oldNamesOnly;
    }

    /** True when the class file holds this text as a whole constant (two length bytes, then the text). */
    static boolean hasName(byte[] classFile, String name) {
        byte[] text = name.getBytes(StandardCharsets.UTF_8);
        byte[] needle = new byte[text.length + 3];
        needle[0] = 1; // constant pool tag of a text entry
        needle[1] = (byte) (text.length >> 8);
        needle[2] = (byte) text.length;
        System.arraycopy(text, 0, needle, 3, text.length);
        outer:
        for (int i = 0; i + needle.length <= classFile.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (classFile[i + j] != needle[j]) continue outer;
            }
            return true;
        }
        return false;
    }
}
