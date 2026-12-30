package io.github.hiveko.vanillafinest.fixes;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * Which mod versions each module was made and tested for, per Minecraft version
 * ({@value #FILE}, in platform/mc&lt;version&gt;/resources). A module is only applied when its mod is
 * installed in one of those versions; with any other version it stays off and says so in the log.
 *
 * <p>Keys are mod ids ({@code elytratrails}), or mod id plus a sub-module ({@code iris.glint}). Values
 * are comma-separated version numbers, compared with the number part of the installed version
 * ("1.6.10" for "1.6.10-26.3", "0.2.20" for "0.2.20-beta"). "1.11.*" accepts any 1.11.x. A key that is
 * missing means this jar has no such module.
 */
public final class ModuleCheck {
    static final String FILE = "modpack-patches.modules.properties";
    private static Properties spec;

    private ModuleCheck() {}

    private static synchronized Properties spec() {
        if (spec == null) {
            Properties props = new Properties();
            try (InputStream in = ModuleCheck.class.getClassLoader().getResourceAsStream(FILE)) {
                if (in != null) props.load(in);
            } catch (IOException e) {
                // no list: every version-checked module stays off
            }
            spec = props;
        }
        return spec;
    }

    /** Mod id of a module key ("iris" for "iris.glint"). */
    public static String modId(String key) {
        int dot = key.indexOf('.');
        return dot < 0 ? key : key.substring(0, dot);
    }

    /** True when this jar has the module (its key is in the list). */
    public static boolean inThisVersion(String key) {
        return spec().getProperty(key) != null;
    }

    /** True when the module's mod is installed in a version the module was made for. */
    public static boolean matches(String key) {
        String expected = spec().getProperty(key);
        Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer(modId(key));
        if (expected == null || mod.isEmpty()) return false;
        return matchesVersion(expected, mod.get().getMetadata().getVersion().getFriendlyString());
    }

    static boolean matchesVersion(String expected, String version) {
        String found = plain(numberPart(version));
        for (String pattern : expected.split(",")) {
            pattern = plain(pattern.trim());
            if (pattern.isEmpty()) continue;
            boolean ok = pattern.equals("*") // any version: modules that only change shown text and check what they find
                    || pattern.endsWith(".*")
                    ? found.startsWith(pattern.substring(0, pattern.length() - 1))
                    : found.equals(pattern);
            if (ok) return true;
        }
        return false;
    }

    /** "Elytra Contrails 1.6.10" style text of the versions a module was made for. */
    public static String expectedText(String key) {
        String expected = spec().getProperty(key, "?");
        if (expected.trim().equals("*")) return modName(modId(key)) + " (any version)";
        return modName(modId(key)) + " " + expected.replace(".*", ".x").replace(",", " or").trim();
    }

    /** The installed mod's full version, or "not installed". */
    public static String installedVersion(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("not installed");
    }

    /** The mod's display name, or its id. */
    public static String modName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getName())
                .orElse(modId);
    }

    /**
     * The version without leading zeros in its parts ("4.6" for "4.06"): Fabric shows Extreme Sound Muffler's
     * "4.06" as "4.6", so both spellings must match.
     */
    static String plain(String version) {
        StringBuilder out = new StringBuilder();
        for (String part : version.split("\\.", -1)) {
            if (out.length() > 0) out.append('.');
            out.append(part.matches("\\d+") ? part.replaceFirst("^0+(?=\\d)", "") : part);
        }
        return out.toString();
    }

    static String numberPart(String version) {
        int end = 0;
        while (end < version.length() && digit(version.charAt(end))) {
            end++;
            if (end + 1 < version.length() && version.charAt(end) == '.' && digit(version.charAt(end + 1))) {
                end++;
            }
        }
        return end == 0 ? version : version.substring(0, end);
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }
}
