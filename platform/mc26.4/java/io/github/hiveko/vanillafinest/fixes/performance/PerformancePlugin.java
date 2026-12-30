package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;
import io.github.hiveko.vanillafinest.fixes.PatchOwners;
import java.lang.reflect.Modifier;
import java.util.Collection;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.InsnList;
import org.spongepowered.asm.mixin.injection.InjectionPoint;
import org.spongepowered.asm.mixin.injection.points.BeforeInvoke;
import org.spongepowered.asm.mixin.injection.struct.InjectionPointData;
import org.spongepowered.asm.mixin.refmap.IMixinContext;

public final class PerformancePlugin extends ArenaSelection {
    @Override boolean motionOwned() { return PatchOwners.motion(); }

    @Override void selectExtra(FabricLoader loader) {
        // Old Extra jars redirect the same clone. Newer diagnostics-only hooks can coexist.
        add(supportsLightPages(loader) && supportsLightCopyPoint(),
                "LightMapMixin", "LightCloneMixin", "LightCopyMixin");
    }

    private static boolean supportsLightPages(FabricLoader loader) {
        return PerformanceOptions.LIGHT_PAGES_ENABLED
                && loader.getModContainer("vf_frame_trials_extra")
                    .map(mod -> mod.findPath("io/github/hiveko/frametrials/mixin/LightCloneMixin.class").isEmpty())
                    .orElse(true)
                && matches("minecraft", "26.4.1",
                "net/minecraft/world/level/lighting/BlockLightSectionStorage$BlockDataLayerStorageMap.class",
                "D7199CF409D1071B3146E060838B5AAA7C2DE77FCF07169F61117B79DC7CA435",
                "net/minecraft/world/level/lighting/DataLayerStorageMap.class",
                "ED9F00378ED284141823079BC844840432D5A34E86CB121DD7583D28C0B2CF97",
                "net/minecraft/world/level/lighting/LayerLightSectionStorage.class",
                "3F06CFD12E680B25522DB599203703218A6FA32D5546DD4A54E3A6EBFAF491ED",
                "net/minecraft/world/level/lighting/SkyLightSectionStorage$SkyDataLayerStorageMap.class",
                "8F208949F8F14B6BF9D0B9C253B4539704D9E06BDCA9DE79296033D0292B43BD",
                "net/minecraft/world/level/lighting/BlockLightSectionStorage.class",
                "A732289C111D6E5913E7C8C1D44C176B52B22697433E5E667404BB01D6524505",
                "net/minecraft/world/level/lighting/SkyLightSectionStorage.class",
                "65673A1E5696E44DFA9606E6243653B244C076A5A156AEE0794401DD7F4B3090");
    }

    // Optional match counts cannot protect against a failure while Mixin parses the point.
    private static boolean supportsLightCopyPoint() {
        try {
            var data = InjectionPointData.class;
            if (data.isInterface() || !IMixinContext.class.isInterface()) {
                throw new ReflectiveOperationException("Unexpected Mixin context or injection data type");
            }
            BeforeInvoke.class.getConstructor(data);
            checkLightMethod(BeforeInvoke.class, "find", boolean.class, String.class, InsnList.class, Collection.class);
            checkLightMethod(data, "get", boolean.class, String.class, boolean.class);
            checkLightMethod(data, "getMixin", IMixinContext.class);
            checkLightMethod(IMixinContext.class, "getTargetClassRef", String.class);

            // Resolve the same name as @At without initializing the point during plugin setup.
            Class.forName(LightCopyInvoke.ID, false, PerformancePlugin.class.getClassLoader())
                    .asSubclass(InjectionPoint.class).getConstructor(data);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LOG.warn("Skipping light pages. Incompatible Mixin injection point ({}). Using vanilla copies.",
                    failure.toString());
            return false;
        }
    }

    private static void checkLightMethod(Class<?> owner, String name, Class<?> result, Class<?>... parameters)
            throws NoSuchMethodException {
        var method = owner.getMethod(name, parameters);
        int flags = method.getModifiers();
        if (!Modifier.isPublic(owner.getModifiers()) || method.getReturnType() != result || Modifier.isStatic(flags)
                || (!owner.isInterface() && Modifier.isAbstract(flags))) {
            throw new NoSuchMethodException(owner.getName() + "." + name);
        }
    }
}
