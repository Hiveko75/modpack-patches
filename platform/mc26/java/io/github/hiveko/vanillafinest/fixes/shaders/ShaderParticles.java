package io.github.hiveko.vanillafinest.fixes.shaders;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;
import io.github.hiveko.vanillafinest.fixes.ModuleCheck;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Particles that are not spawned while an Iris shader pack is in use (Minecraft 26.x).
 *
 * <p>Made for the haze of the Atmosphere resource pack (Polytone GPU particles); the mod Atmosphere Tweaks, which draws
 * the same haze and rain rings itself, asks the same lists through {@link #linkAtmosphereTweaks}. Without the Polytone
 * GPU particles module (every version but 26.3, or another Polytone version) GPU particles are not seen with a shader
 * pack at all, so all of the haze is left out ({@value #DEFAULT_IDS}). Where that module draws them after the shader
 * pack, the general list is empty and the per-pack rules decide ({@value #DEFAULT_BY_PACK_WITH_GPU_FIX}): the Nether
 * haze is spawned only with Mellow, which has no Nether haze of its own, and the End haze with every shader pack but
 * Eclipse and Bliss, which have their own; the Overworld haze and the mist stay with all of them.
 * A resource pack cannot tell that a shader pack is in use, so this module does it: the
 * listed particles are dropped where the game adds a particle to the world (ClientLevel.doAddParticle, which
 * every way of spawning a particle on the client ends in). Polytone itself is not touched.
 *
 * <p>Particles already in the air when the shader pack is switched on live out their time (the haze: six
 * seconds). When the shader pack is switched off, the particles come back as they are spawned again.
 *
 * <p>Settings in config/modpack-patches.properties, read again when the file changes:
 * {@value #ENABLED_KEY}=false switches the module off; {@value #IDS_KEY} is the list of particle ids, separated
 * by commas (default: see above).
 *
 * <p>Particles can also be left out for one shader pack only ({@value #BY_PACK_KEY}): by default the game's rain
 * splashes ({@code minecraft:rain}) and the Atmosphere pack's rain rings with Eclipse, which draws its own ripples
 * on water and on wet ground. A rule applies when the shader pack's name (as Iris shows it, file name included)
 * contains the text before the "=", in any letter case; several texts joined by "&" must all be in the name, and a
 * text starting with "!" must not be (so {@code Unbound&!Euphoria} is Complementary Unbound without Euphoria
 * Patches, and {@code !Mellow} is every shader pack but Mellow). Default: Eclipse, Bliss and plain Unbound. Format: {@code Eclipse=minecraft:rain,vf_atmosphere:rain_ring;
 * OtherPack=...}. An empty value switches the per-pack rules off.
 *
 * <p>Nothing is compiled against Iris: its state is read by name ({@code IrisApi.getInstance().isShaderPackInUse()})
 * twice a second. If that cannot be reached, the module turns itself off.
 */
public final class ShaderParticles {
    /** Hand-editable: "false" switches this module off. */
    public static final String ENABLED_KEY = "shaders.hide_particles";
    /** Hand-editable: the particle ids to leave out while a shader pack is in use, separated by commas. */
    public static final String IDS_KEY = "shaders.hidden_particles";
    public static final String DEFAULT_IDS = "vf_atmosphere:nether_haze,vf_atmosphere:end_haze,"
            + "vf_atmosphere:overworld_haze,vf_atmosphere:overworld_mist";
    public static final String DEFAULT_IDS_WITH_GPU_FIX = "";

    /** The setting of the Polytone GPU particles module (26.3): "false" switches that module off. */
    public static final String GPU_FIX_KEY = "shaders.polytone_gpu_particles_after_final";
    /** Set by the Polytone GPU particles module when it turns itself off after a failure. */
    private static volatile boolean gpuFixFailed;

    /** Called by the Polytone GPU particles module when it has turned itself off. */
    public static void gpuFixTurnedOff() {
        gpuFixFailed = true;
    }

    /**
     * True where the Polytone GPU particles module really draws GPU particles after the shader pack: made for the
     * installed Polytone, not switched off in the settings and not turned off by a failure. Without it the haze
     * would be spawned and never seen, so the lists fall back to the ones that leave it out.
     */
    static boolean gpuFix() {
        return ModuleCheck.matches("polytone.gpu") && !gpuFixFailed
                && "true".equalsIgnoreCase(FixesSettings.get(GPU_FIX_KEY, "true").trim());
    }

    /** Set when Atmosphere Tweaks is linked and draws its haze after the shader pack itself (its 26.x files). */
    private static volatile boolean atmosphereTweaksShown;

    /**
     * True where the haze is seen with a shader pack: Polytone's through the GPU particles module (26.3), or
     * Atmosphere Tweaks', which draws after the shader pack's last pass by itself. Then the finer lists apply: the
     * Nether haze only with Mellow, the End haze not with Eclipse and Bliss, the Overworld haze with every pack.
     * Beside Polytone only its own module counts, because Atmosphere Tweaks leaves the haze to the resource pack then.
     */
    static boolean hazeShown() {
        return gpuFix() || atmosphereTweaksShown && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("polytone");
    }

    /** The default list: empty where the haze is seen with a shader pack. */
    static String defaultIds() {
        return hazeShown() ? DEFAULT_IDS_WITH_GPU_FIX : DEFAULT_IDS;
    }
    /** Hand-editable: particles left out only with a shader pack whose name contains the given text. */
    public static final String BY_PACK_KEY = "shaders.hidden_particles_by_pack";
    public static final String DEFAULT_BY_PACK = "Eclipse=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain;"
            + "Bliss=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain;"
            + "Unbound&!Euphoria=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain";
    /** The per-pack rules where the Polytone GPU particles module draws the haze after the shader pack. */
    public static final String DEFAULT_BY_PACK_WITH_GPU_FIX = "!Mellow=vf_atmosphere:nether_haze;"
            + "Eclipse=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain,vf_atmosphere:end_haze;"
            + "Bliss=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain,vf_atmosphere:end_haze;"
            + "Unbound&!Euphoria=minecraft:rain,vf_atmosphere:rain_ring,vf_atmosphere:rain_ring_plain";

    /** The default per-pack rules: with the haze rules where the Polytone GPU particles module is active. */
    static String defaultByPack() {
        return hazeShown() ? DEFAULT_BY_PACK_WITH_GPU_FIX : DEFAULT_BY_PACK;
    }
    private static final long CHECK_NANOS = 500_000_000L;
    private static final Logger LOGGER = LoggerFactory.getLogger("Modpack Patches");

    private static volatile boolean disabled;

    // A worker finishing an old lookup can only write to its own generation.
    static final class Rules {
        private final Set<String> ids;
        final boolean hiding;
        private final Map<Object, Boolean> known = new ConcurrentHashMap<>();

        Rules(Set<String> ids, boolean active) {
            this.ids = Set.copyOf(ids);
            hiding = active && !ids.isEmpty();
        }

        boolean hides(String id) {
            return hiding && ids.contains(id);
        }

        Boolean cached(Object type) {
            return known.get(type);
        }

        boolean remember(Object type, String id) {
            boolean listed = hides(id);
            known.put(type, listed);
            return listed;
        }
    }

    private static volatile Rules current = new Rules(Set.of(), false);
    private static volatile long checkedAt;
    private static volatile boolean checkedOnce;
    private static boolean loggedActive;
    private static boolean loggedHiding;

    private static Object irisApi;
    private static Method packInUse;
    /** {@code Iris.getCurrentPackName()}; null when this Iris has none (then only the general list is used). */
    private static Method packName;
    private static boolean packNameLooked;

    private ShaderParticles() {}

    /** Atmosphere Tweaks asks about its parts by the names of the resource pack's particles, which have this namespace. */
    private static final String PACK_NAMESPACE = "vf_atmosphere:";

    /**
     * True while this particle id is on the lists right now. For things that are not particles of the game: Atmosphere
     * Tweaks draws its haze and rain rings itself, so they never pass {@link #hidden}.
     */
    public static boolean hiddenId(String id) {
        if (disabled || id == null) return false;
        long now = System.nanoTime();
        if (!checkedOnce || now - checkedAt >= CHECK_NANOS) check(now);
        Rules rules = current;
        return rules.hides(id);
    }

    /**
     * Hands the lists to Atmosphere Tweaks, which asks on every tick whether its Nether haze, End haze, Overworld haze
     * or rain rings are to be left out (its class api.Parts, reached by name; nothing is compiled against it). The
     * ids are the resource pack's ({@code vf_atmosphere:nether_haze} and so on), so the settings need no change.
     * Its 26.x files draw them after the shader pack's last pass, as the Polytone GPU particles module did for
     * Polytone on 26.3, so the lists made for that apply ({@link #hazeShown}). Called once at start-up.
     */
    public static void linkAtmosphereTweaks() {
        try {
            Class<?> parts = Class.forName("io.github.hiveko.atmospheretweaks.api.Parts", true, ShaderParticles.class.getClassLoader());
            java.util.function.Predicate<String> leftOut = part -> hiddenId(PACK_NAMESPACE + part);
            parts.getMethod("leftOutWhen", java.util.function.Predicate.class).invoke(null, leftOut);
            atmosphereTweaksShown = Boolean.TRUE.equals(parts.getMethod("shownWithShaderPacks").invoke(null));
            LOGGER.info("Shader particles module: Atmosphere Tweaks leaves its haze and rain rings out by these lists ({})",
                    atmosphereTweaksShown ? "it draws after the shader pack, so the lists per shader pack apply"
                            : "a shader pack covers its haze, so all of it is left out");
        } catch (ClassNotFoundException e) {
            LOGGER.info("Shader particles module: this Atmosphere Tweaks file cannot be asked to leave parts out (older than 27 Dec 2026)");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("Shader particles module: could not reach Atmosphere Tweaks ({})", e.toString());
        }
    }

    /** True when this particle is to be left out right now. */
    public static boolean hidden(ParticleOptions particle) {
        if (disabled || particle == null) return false;
        long now = System.nanoTime();
        if (!checkedOnce || now - checkedAt >= CHECK_NANOS) check(now);
        Rules rules = current;
        if (!rules.hiding) return false;
        Object type = particle.getType();
        if (type == null) return false;
        Boolean listed = rules.cached(type);
        if (listed == null) {
            listed = rules.remember(type, String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType())));
        }
        if (listed && !loggedHiding) {
            loggedHiding = true;
            LOGGER.info("Shader particles module: {} not spawned while a shader pack is in use", rules.ids);
        }
        return listed;
    }

    private static synchronized void check(long now) {
        if (checkedOnce && now - checkedAt < CHECK_NANOS) return;
        try {
            boolean enabled = "true".equalsIgnoreCase(FixesSettings.get(ENABLED_KEY, "true").trim());
            Set<String> wanted = new HashSet<>();
            for (String id : FixesSettings.get(IDS_KEY, defaultIds()).split(",")) {
                id = id.trim();
                if (!id.isEmpty()) wanted.add(id.indexOf(':') < 0 ? "minecraft:" + id : id);
            }
            if (packInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, ShaderParticles.class.getClassLoader());
                irisApi = api.getMethod("getInstance").invoke(null);
                packInUse = api.getMethod("isShaderPackInUse");
            }
            boolean inUse = Boolean.TRUE.equals(packInUse.invoke(irisApi));
            if (inUse) wanted.addAll(forPack(currentPackName()));
            current = new Rules(wanted, enabled && inUse);
            if (!loggedActive) {
                loggedActive = true;
                LOGGER.info("Shader particles module active ({} left out while a shader pack is in use)", wanted);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            current = new Rules(Set.of(), false);
            LOGGER.warn("Shader particles module turned itself off: Iris' shader pack state could not be reached ({})", e.toString());
        }
        checkedAt = now;
        checkedOnce = true;
    }

    /** The particle ids of the per-pack rules that match this shader pack name. */
    private static Set<String> forPack(String name) {
        Set<String> out = new HashSet<>();
        if (name == null || name.isEmpty()) return out;
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        for (String rule : FixesSettings.get(BY_PACK_KEY, defaultByPack()).split(";")) {
            int eq = rule.indexOf('=');
            if (eq <= 0) continue;
            if (!packMatches(rule.substring(0, eq), lower)) continue;
            for (String id : rule.substring(eq + 1).split(",")) {
                id = id.trim();
                if (!id.isEmpty()) out.add(id.indexOf(':') < 0 ? "minecraft:" + id : id);
            }
        }
        if (!out.isEmpty() && !loggedPack.equals(name)) {
            loggedPack = name;
            LOGGER.info("Shader particles module: {} also left out with shader pack {}", out, name);
        }
        return out;
    }

    private static String loggedPack = "";

    /** "Unbound&!Euphoria": every plain text must be in the name, every "!" text must not be. */
    private static boolean packMatches(String pattern, String lowerName) {
        boolean any = false;
        for (String part : pattern.split("&")) {
            String t = part.trim().toLowerCase(java.util.Locale.ROOT);
            boolean not = t.startsWith("!");
            if (not) t = t.substring(1).trim();
            if (t.isEmpty()) continue;
            if (lowerName.contains(t) == not) return false;
            any = true;
        }
        return any;
    }

    /** The shader pack's name as Iris shows it, or null when it cannot be read. */
    private static String currentPackName() {
        try {
            if (!packNameLooked) {
                packNameLooked = true;
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris", true, ShaderParticles.class.getClassLoader());
                packName = iris.getMethod("getCurrentPackName");
            }
            if (packName == null) return null;
            Object name = packName.invoke(null);
            return name == null ? null : name.toString();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            packName = null;
            return null; // per-pack rules stay off; the general list still works
        }
    }
}
