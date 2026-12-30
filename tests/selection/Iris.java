package net.irisshaders.iris;

/** Test-only reflective surface for the optional pack name. */
public final class Iris {
    private Iris() {}

    public static Object getCurrentPack() {
        return java.util.Optional.empty();
    }

    public static String getCurrentPackName() {
        return null;
    }
}
