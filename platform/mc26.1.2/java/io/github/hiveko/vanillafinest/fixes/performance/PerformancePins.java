package io.github.hiveko.vanillafinest.fixes.performance;

import io.github.hiveko.vanillafinest.fixes.performance.PerformanceFingerprints.*;
import java.util.Set;

/** Verified versions and class fingerprints for 26.1.2. */
final class PerformancePins {
    private PerformancePins() {}

    static final String GAME = "26.1.2";
    static final Chunks CHUNKS = new Chunks(
            "E7B3DA1EE516413D2C8BD3C9E2F04A201D434E05335C858EB5D7DC1EB50F7683",
            "B46DF479A48FF20ACCC20F55344E8BCEE8F3CE4C37DF53A63537912D38D76DEC");
    static final Sodium SODIUM = new Sodium("0.9.1+mc26.1.2", Buffers.MC26_1_2_AND_26_2);
    static final Smoke SMOKE = new Smoke("4.11.3+26.1.2",
            "92BE4060BFCFACC2E221AC1378BA9BD568E4C704D1CE6E328E43196A42A1AD6A",
            new Particles(
                    "3A901771FBBB53FF97214E473C1DEDCD2AB05341508E07EB590FABE17ED68517",
                    "322173F49FC3276020B9CDD6D6FA2F82C7A030E543E7DBCF05D705D843CB0851"));
    static final Set<String> ASYNC_VERSIONS = Set.of("26.1.5.1-alpha.1");
}
