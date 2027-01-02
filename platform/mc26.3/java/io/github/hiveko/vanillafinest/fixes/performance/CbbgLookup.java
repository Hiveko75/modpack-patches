package io.github.hiveko.vanillafinest.fixes.performance;

import static io.github.hiveko.vanillafinest.fixes.performance.PerformanceChecks.matches;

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
    private static final String V1_5_0 = "1.5.0+mc26.3-fabric";
    private static final String V1_5_1 = "1.5.1+mc26.3-fabric";
    private static final Map<String, String> OWNERS = Map.of(
            V1_5_0, "com.qb20nh.cbbg.render.e",
            V1_5_1, "com.qb20nh.cbbg.render.f");

    private CbbgLookup() {}

    static Set<String> versions() {
        return OWNERS.keySet();
    }

    private static String installed() {
        return FabricLoader.getInstance().getModContainer("cbbg")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    public static boolean supported() {
        // Independent of Sodium, terrain and bulk preload settings. Verify before loading CBBG classes.
        return switch (installed()) {
            case V1_5_0 -> cbbg150();
            case V1_5_1 -> cbbg151();
            default -> false;
        };
    }

    private static boolean cbbg150() {
        return matches("cbbg", V1_5_0,
                "com/qb20nh/cbbg/CbbgClient.class",
                "08C22FB0E67C17CBEA29212904748ADF2EE30FD07B8794749F6E84AA2D0E45A1",
                "com/qb20nh/cbbg/mixin/PipelineCacheMixin.class",
                "D857FD5AD6D039D3EF1DB28A58CFAC759AF7FC4B5BF6BF755202BEBF08D18245",
                "com/qb20nh/cbbg/mixin/FrontendRenderPassMixin.class",
                "76B2399F7D31B980B38B3403B0B5F0E95D6C0A2F6BB183533CAF9B2D5CF64DC8",
                "com/qb20nh/cbbg/render/e.class",
                "A73371A7BD6D6A5606624A83C94EF9F6352F184B91DB17F1ABAEF5E8CC894975",
                "com/qb20nh/cbbg/render/e$a.class",
                "84F3C215070C9BF4BF5C8CE3714A8C43B0AB1010293AF4AFCF2639D67AF85172",
                "com/qb20nh/cbbg/render/k.class",
                "65BFFFA54696384D8E325A1385176B9E032D410B638B7E2F0A1354C48593F260");
    }

    // The same lookup under new names. It now keeps each pipeline's variants on the compiled object itself.
    private static boolean cbbg151() {
        return matches("cbbg", V1_5_1,
                "com/qb20nh/cbbg/CbbgClient.class",
                "7419D0957C2B1F8A623609CBC37255C02B4A8490842F069C65D10381BB3AEE05",
                "com/qb20nh/cbbg/mixin/PipelineCacheMixin.class",
                "745ED522562838F477C67C0EB5386E199DC3D0FD500450081FE680C814071F2A",
                "com/qb20nh/cbbg/mixin/FrontendRenderPassMixin.class",
                "AE523B463BCAC51C9BA3F918E5B89100E84C7ABACC7FC0CA12C772EB79C01E71",
                "com/qb20nh/cbbg/mixin/FrontendPipelineSourceMixin.class",
                "E8B5E5C1E58A52AB2DE48FFD52DC658344D9B02341D0539C2C9AFC1ACDD43016",
                "com/qb20nh/cbbg/render/f.class",
                "581706CFA4E889F3F3FC14C70280F13CD7AD2224C89D737CC1AD9D025FFF8330",
                "com/qb20nh/cbbg/render/f$a.class",
                "3FAA20A731488993937766B918DBA595CE9EB95A2CEF1C724F1C52461D62D684",
                "com/qb20nh/cbbg/render/f$b.class",
                "08BC494AAAC9CC86F5D6ECC8FDAD70992D6535ADAABA53C2BDE0CB8B4B7356E0",
                "com/qb20nh/cbbg/render/o.class",
                "5AD347B2A0FCA0D76E8D240D517244A6ADDFE8D5E6980B47F0393D212A6BAB32");
    }

    /** Answers the variant for the given attachments, or the given pipeline when there is nothing to swap. */
    public static Method find() throws ReflectiveOperationException {
        String version = installed();
        String owner = OWNERS.get(version);
        if (owner == null) throw new ClassNotFoundException("No known float lookup in CBBG " + version);
        return Class.forName(owner).getMethod("a", CompiledRenderPipeline.class, List.class);
    }
}
