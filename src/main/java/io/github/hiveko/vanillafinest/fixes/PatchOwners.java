package io.github.hiveko.vanillafinest.fixes;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;

/** Inspect only the owning jar. Published builds and forks can share a version number. */
public final class PatchOwners {
    private PatchOwners() {}

    private static boolean has(String id, String path) {
        return FabricLoader.getInstance().getModContainer(id).flatMap(mod -> mod.findPath(path)).isPresent();
    }

    public static boolean presentation(String feature) {
        return has("presentation-tweaks", "io/github/hiveko/presentationtweaks/" + feature + ".class");
    }

    // On 26.2 and 26.3 the same Sodium terrain shader is used at load and in the world.
    public static boolean sharedTerrain() {
        return FabricLoader.getInstance().getModContainer("presentation-tweaks")
                .map(mod -> mod.getMetadata().getCustomValue("hiveko:shared_terrain_preload_v1"))
                .filter(value -> value.getType() == CustomValue.CvType.BOOLEAN)
                .map(CustomValue::getAsBoolean).orElse(false);
    }

    public static boolean motion() {
        return has("touch_n_motion", "strm/touchnmotion/fabric/MotionStartup.class");
    }

    static boolean core() {
        return has("emf_compat_core", "strm/emfcompat/core/fabric/PosePreload.class");
    }

    public static boolean floatApi() {
        return has("cbbg", "com/qb20nh/cbbg/compat/PipelineWarmUp.class");
    }
}
