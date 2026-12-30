package io.github.hiveko.vanillafinest.fixes;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Explicit startup allowlist. No optional mod types in signatures or class literals. */
final class FlightClasses {
    private FlightClasses() {}

    static void select(String groups, Predicate<String> matches, Consumer<String> load) {
        Set<String> enabled = Arrays.stream(groups.split(",")).map(String::strip).collect(Collectors.toSet());
        Predicate<String> on = name -> enabled.contains("all") || enabled.contains(name);
        vanillaClasses(on, matches, load);
        entityClasses(on, matches, load);
        renderingClasses(on, matches, load);
        modelClasses(on, matches, load);
        animationAndSoundClasses(on, matches, load);
    }

    private static void vanillaClasses(Predicate<String> on, Predicate<String> matches, Consumer<String> load) {
        if (on.test("vanilla")) {
            load.accept("com.mojang.serialization.JavaOps$FixedMapBuilder");
            // Loom remaps these class literals on the older clients. They do not initialize the classes.
            load.accept(net.minecraft.client.renderer.entity.ArmorStandRenderer.class.getName());
            load.accept(net.minecraft.client.renderer.entity.ItemFrameRenderer.class.getName());
            load.accept(net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer.class.getName());
            load.accept(net.minecraft.client.resources.sounds.ElytraOnPlayerSoundInstance.class.getName());
            // Only 26.x ships the remaining names without remapping.
            if (matches.test("minecraft.preload")) {
                load.accept("net.minecraft.client.renderer.entity.ArmorModelSet$1");
                load.accept("net.minecraft.client.resources.metadata.animation.VillagerMetadataSection$Hat");
                if (matches.test("minecraft.submit")) {
                    load.accept("net.minecraft.client.renderer.feature.ShadowFeatureRenderer$Submit");
                    load.accept("net.minecraft.client.renderer.feature.TextFeatureRenderer$Submit");
                    load.accept("net.minecraft.client.renderer.feature.TextFeatureRenderer$GlyphRenderer");
                }
                if (matches.test("minecraft.palette"))
                    load.accept("net.minecraft.client.resources.metadata.texture.PaletteMetadataSection");
            }
        }
    }

    private static void entityClasses(Predicate<String> on, Predicate<String> matches, Consumer<String> load) {
        if (on.test("armorstands") && matches.test("armorstands.preload")) {
            load.accept("me.roundaround.armorstands.client.network.ClientNetworking");
            load.accept("me.roundaround.armorstands.client.gui.screen.ArmorStandRotateScreen");
            load.accept("me.roundaround.armorstands.client.gui.screen.ArmorStandPoseScreen");
            load.accept("me.roundaround.armorstands.client.gui.screen.ArmorStandPresetsScreen");
        }
        if (on.test("contrails") && matches.test("elytratrails")) {
            load.accept("dbrighthd.elytratrails.util.ModelTransformationUtil");
            load.accept("dbrighthd.elytratrails.rendering.WingTipSampler");
            if (matches.test("elytratrails.model")) {
                load.accept("dbrighthd.elytratrails.rendering.WingTipSampler$ResolvedEmitterPoint");
                load.accept("io.github.hiveko.vanillafinest.fixes.elytratrails.FirstPersonSnap");
                load.accept("io.github.hiveko.vanillafinest.fixes.elytratrails.PlayerModelSkip");
                if (matches.test("minecraft.submit"))
                    load.accept("io.github.hiveko.vanillafinest.fixes.elytratrails.NotThisFrame");
                if (matches.test("entity_model_features.preload"))
                    load.accept("dbrighthd.elytratrails.compat.emf.EmfWingTipHooks");
            }
        }
    }

    private static void renderingClasses(Predicate<String> on, Predicate<String> matches, Consumer<String> load) {
        if (on.test("asyncparticles") && matches.test("asyncparticles.preload") && matches.test("lambdynlights"))
            load.accept("fun.qu_an.minecraft.asyncparticles.client.compat.lambdynlights.LambDynLightsCompat");
        if (on.test("moreculling") && matches.test("moreculling.preload")) {
            load.accept("ca.fxco.moreculling.utils.DirectionUtils$1");
            if (matches.test("minecraft.preload"))
                load.accept("ca.fxco.moreculling.api.renderers.modelsubmit.BlockModelSubmitWithoutFace");
        }
        if (on.test("sodium") && matches.test("sodium.preload")) {
            load.accept("net.caffeinemc.mods.sodium.client.render.frapi.mesh.MeshImpl");
            if (matches.test("minecraft.submit"))
                load.accept("net.caffeinemc.mods.sodium.client.render.vertex.VertexFormatOffsetCache");
        }
    }

    private static void modelClasses(Predicate<String> on, Predicate<String> matches, Consumer<String> load) {
        if (on.test("etf") && matches.test("entity_texture_features.preload")) {
            load.accept("traben.entity_texture_features.features.texture_handlers.ETFDirectory");
            load.accept("traben.entity_texture_features.features.texture_handlers.ETFTexture");
            load.accept("traben.entity_texture_features.features.texture_handlers.ETFTextureVariator$ETFTextureMultiple$1");
        }
        if (on.test("emf") && matches.test("emf_compat_core.preload") && matches.test("entity_model_features.preload")) {
            load.accept("strm.emfcompat.core.SavedPoses");
            if (matches.test("emf_compat_core.poses")) {
                load.accept("strm.emfcompat.core.PauseOverride");
                load.accept("strm.emfcompat.core.PoseInterpolator");
            }
        }
    }

    private static void animationAndSoundClasses(Predicate<String> on, Predicate<String> matches, Consumer<String> load) {
        if (on.test("motion") && matches.test("touch_n_motion")) {
            load.accept("strm.touchnmotion.ride.MountShape");
            load.accept("strm.touchnmotion.ride.MountShapes");
            load.accept("strm.touchnmotion.ride.shape.PartShape");
        }
        if (on.test("fwa") && matches.test("fwa.preload")) {
            load.accept("fr.madu59.fwa.rendering.AnimationRenderer");
            if (matches.test("minecraft.preload")) load.accept("fr.madu59.fwa.Animations$Bucket");
        }
        if (on.test("footsteps") && matches.test("presencefootsteps.preload"))
            load.accept("eu.ha3.presencefootsteps.world.Substrates");
    }
}
