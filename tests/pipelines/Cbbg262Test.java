package io.github.hiveko.vanillafinest.fixes.performance;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mockStatic;

/** Independently model the two version-specific entries in the 26.2 Fabric files. */
class Cbbg262Test extends SelectionFixture {
    private static final String OLD = "1.5.0+mc26.2-fabric";
    private static final String NEW = "1.5.1+mc26.2-fabric";
    private static final String CLIENT = "com/qb20nh/cbbg/CbbgClient.class";
    private static final String FORMAT = "com/qb20nh/cbbg/render/g.class";
    private static final Map<String, String> CLIENT_HASH = Map.of(
            OLD, "E837D250343E222434776477A007DB72E9CD84F07669D1505462415EB1DA735F",
            NEW, "F265EE65EE9A9B263B53D2BE14B1F0F4889692F304E2F86596BEE5BC9BEE942A");
    private static final Map<String, String> FORMAT_HASH = Map.of(
            OLD, "8673206593BFB087A1CECBF9A21EF5505459DA382568001FF4826C5C7F509705",
            NEW, "9FC4551DCAF354D6C7F476AF55FAB08DCA4C22C02FA3CF04CCDC6D4810AF29EA");

    @Test
    void rejectsEachSwappedClassAndAnUnknownLabel() {
        assumeTrue("26.2".equals(PerformancePins.GAME));
        useRealChecks();
        option("terrainPipelines", true);
        for (String version : Set.of(OLD, NEW)) {
            String other = OLD.equals(version) ? NEW : OLD;
            assertTrue(selected(version, version, version));
            assertFalse(selected(version, other, version));
            assertFalse(selected(version, version, other));
            assertFalse(selected(version, other, other));
        }
        assertFalse(selected("1.5.2+mc26.2-fabric", OLD, OLD));
    }

    private boolean selected(String label, String client, String format) {
        installMod("cbbg", label);
        var hashes = Map.of(CLIENT, CLIENT_HASH.get(client), FORMAT, FORMAT_HASH.get(format));
        try (var checks = mockStatic(PerformanceChecks.class, call -> {
            if ("flag".equals(call.getMethod().getName())) return call.callRealMethod();
            if (!"cbbg".equals(call.getArgument(0))) return true;
            Object versions = call.getArgument(1);
            if (versions instanceof Set<?> supported) return supported.contains(label);
            if (!label.equals(versions)) return false;
            String[] pins = (String[]) call.getRawArguments()[2];
            for (int i = 0; i < pins.length; i += 2) {
                if (!pins[i + 1].equals(hashes.get(pins[i]))) return false;
            }
            return true;
        })) {
            return PerformanceOptions.read().floatPass();
        }
    }
}
