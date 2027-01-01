package io.github.hiveko.vanillafinest.fixes;

import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 26.3 only. CBBG's own lookup of a pipeline's float variant, {@code FloatPipelines.forAttachments} in its source.
 *
 * <p>Class names in the released files are shortened and can change with every version. In 1.5.1 the old name belongs
 * to another class. Only versions whose files were read are listed.
 */
public final class CbbgLookup {
    public static final String V1_5_0 = "1.5.0+mc26.3-fabric";
    public static final String V1_5_1 = "1.5.1+mc26.3-fabric";
    private static final Map<String, String> OWNERS = Map.of(
            V1_5_0, "com.qb20nh.cbbg.render.e",
            V1_5_1, "com.qb20nh.cbbg.render.f");

    private CbbgLookup() {}

    public static Set<String> versions() {
        return OWNERS.keySet();
    }

    /** The installed version, or an empty text without CBBG. */
    public static String installed() {
        return FabricLoader.getInstance().getModContainer("cbbg")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    public static boolean supported() {
        return OWNERS.containsKey(installed());
    }

    /** Answers the variant for the given attachments, or the given pipeline when there is nothing to swap. */
    public static Method find() throws ReflectiveOperationException {
        String version = installed();
        String owner = OWNERS.get(version);
        if (owner == null) throw new ClassNotFoundException("No known float lookup in CBBG " + version);
        return Class.forName(owner).getMethod("a", CompiledRenderPipeline.class, List.class);
    }
}
