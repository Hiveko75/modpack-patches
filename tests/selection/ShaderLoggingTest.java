package io.github.hiveko.vanillafinest.fixes.shaders;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShaderLoggingTest {
    private static final String MESSAGE = "Shader particles module: {} not spawned while a shader pack is in use";

    @Test
    void unlistedParticleDoesNotConsumeTheMessage() {
        var logger = mock(Logger.class);
        var log = new ShaderParticles.HidingLog(logger);
        var ids = Set.of("minecraft:rain");
        var rules = new ShaderParticles.Rules(ids, true);
        log.record(rules.hides("minecraft:smoke"), rules);
        verifyNoInteractions(logger);
        log.record(rules.hides("minecraft:rain"), rules);
        log.record(true, rules);
        verify(logger).info(MESSAGE, ids);
        verifyNoMoreInteractions(logger);
    }

    @Test
    void overlappingRuleGenerationsLogOnlyTheWinningSet() throws Exception {
        var oldIds = Set.of("minecraft:rain");
        var newIds = Set.of("minecraft:smoke");
        var old = new ShaderParticles.Rules(oldIds, true);
        var current = new ShaderParticles.Rules(newIds, true);
        int workers = 8;
        try (var pool = Executors.newFixedThreadPool(workers)) {
            for (int round = 0; round < 16; round++) {
                var logger = mock(Logger.class);
                var log = new ShaderParticles.HidingLog(logger);
                var start = new CyclicBarrier(workers);
                var tasks = new ArrayList<Future<?>>();
                for (int i = 0; i < workers; i++) {
                    var rules = i % 2 == 0 ? old : current;
                    tasks.add(pool.submit(() -> {
                        start.await(10, TimeUnit.SECONDS);
                        log.record(true, rules);
                        return null;
                    }));
                }
                for (var task : tasks) task.get(15, TimeUnit.SECONDS);
                var calls = mockingDetails(logger).getInvocations();
                assertEquals(1, calls.size());
                var call = calls.iterator().next();
                assertEquals("info", call.getMethod().getName());
                assertEquals(MESSAGE, call.getArgument(0));
                assertTrue(Set.of(oldIds, newIds).contains(call.getArgument(1)));
                log.record(true, current);
                assertEquals(1, mockingDetails(logger).getInvocations().size());
            }
        }
    }
}
