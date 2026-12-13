package io.github.hiveko.vanillafinest.fixes.shaders;

import io.github.hiveko.vanillafinest.fixes.FixesSettings;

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
 * <p>Made for the Nether and End haze of the Vanilla Finest Atmosphere resource pack ({@value #DEFAULT_IDS}, drawn
 * through Polytone). With a shader pack it is hardly visible, because the shader pack draws its own fog over it, but it
 * still costs frame rate. A resource pack cannot tell that a shader pack is in use, so this module does it: the
 * listed particles are dropped where the game adds a particle to the world (ClientLevel.doAddParticle, which
 * every way of spawning a particle on the client ends in). Polytone itself is not touched.
 *
 * <p>Particles already in the air when the shader pack is switched on live out their time (the haze: six
 * seconds). When the shader pack is switched off, the particles come back as they are spawned again.
 *
 * <p>Settings in config/vanilla-finest-fixes.properties, read again when the file changes:
 * {@value #ENABLED_KEY}=false switches the module off; {@value #IDS_KEY} is the list of particle ids, separated
 * by commas (default: {@value #DEFAULT_IDS}).
 *
 * <p>Nothing is compiled against Iris: its state is read by name ({@code IrisApi.getInstance().isShaderPackInUse()})
 * twice a second. If that cannot be reached, the module turns itself off.
 */
public final class ShaderParticles {
    /** Hand-editable: "false" switches this module off. */
    public static final String ENABLED_KEY = "shaders.hide_particles";
    /** Hand-editable: the particle ids to leave out while a shader pack is in use, separated by commas. */
    public static final String IDS_KEY = "shaders.hidden_particles";
    public static final String DEFAULT_IDS = "vf_atmosphere:nether_haze,vf_atmosphere:end_haze";
    private static final long CHECK_NANOS = 500_000_000L;
    private static final Logger LOGGER = LoggerFactory.getLogger("Vanilla Finest Fixes");

    private static volatile boolean disabled;
    /** True while a shader pack is in use and the module is on: only then is the particle looked at. */
    private static volatile boolean hiding;
    private static volatile Set<String> ids = Set.of();
    private static volatile long checkedAt;
    private static volatile boolean checkedOnce;
    private static boolean loggedActive;
    private static boolean loggedHiding;
    /** Particle type -> listed or not; emptied at every check, because a resource reload makes new types. */
    private static final Map<Object, Boolean> KNOWN = new ConcurrentHashMap<>();

    private static Object irisApi;
    private static Method packInUse;

    private ShaderParticles() {}

    /** True when this particle is to be left out right now. */
    public static boolean hidden(ParticleOptions particle) {
        if (disabled || particle == null) return false;
        long now = System.nanoTime();
        if (!checkedOnce || now - checkedAt >= CHECK_NANOS) check(now);
        if (!hiding) return false;
        Object type = particle.getType();
        if (type == null) return false;
        Boolean listed = KNOWN.get(type);
        if (listed == null) {
            listed = ids.contains(String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType())));
            KNOWN.put(type, listed);
        }
        if (listed && !loggedHiding) {
            loggedHiding = true;
            LOGGER.info("Shader particles module: {} not spawned while a shader pack is in use", ids);
        }
        return listed;
    }

    private static synchronized void check(long now) {
        if (checkedOnce && now - checkedAt < CHECK_NANOS) return;
        try {
            boolean enabled = "true".equalsIgnoreCase(FixesSettings.get(ENABLED_KEY, "true").trim());
            Set<String> wanted = new HashSet<>();
            for (String id : FixesSettings.get(IDS_KEY, DEFAULT_IDS).split(",")) {
                id = id.trim();
                if (!id.isEmpty()) wanted.add(id.indexOf(':') < 0 ? "minecraft:" + id : id);
            }
            ids = wanted;
            KNOWN.clear();
            if (packInUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", true, ShaderParticles.class.getClassLoader());
                irisApi = api.getMethod("getInstance").invoke(null);
                packInUse = api.getMethod("isShaderPackInUse");
            }
            hiding = enabled && !wanted.isEmpty() && Boolean.TRUE.equals(packInUse.invoke(irisApi));
            if (!loggedActive) {
                loggedActive = true;
                LOGGER.info("Shader particles module active ({} left out while a shader pack is in use)", wanted);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            disabled = true;
            hiding = false;
            LOGGER.warn("Shader particles module turned itself off: Iris' shader pack state could not be reached ({})", e.toString());
        }
        checkedAt = now;
        checkedOnce = true;
    }
}
