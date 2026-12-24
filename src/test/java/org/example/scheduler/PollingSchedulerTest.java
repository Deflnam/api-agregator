package org.example.scheduler;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PollingSchedulerTest {
    private ScheduledExecutorService executor;
    private PollingScheduler scheduler;

    @AfterEach
    void tearDown() {
        if (scheduler != null) {
            scheduler.shutdown();
        }
    }

    @Test
    void respectsConcurrencyLimitAndStopLifecycle() {
        executor = Executors.newScheduledThreadPool(2);
        scheduler = new PollingScheduler(executor);

        AtomicInteger active = new AtomicInteger(0);
        AtomicInteger maxObserved = new AtomicInteger(0);
        AtomicInteger completed = new AtomicInteger(0);

        Runnable task = () -> {
            int current = active.incrementAndGet();
            maxObserved.accumulateAndGet(current, Math::max);
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                active.decrementAndGet();
                completed.incrementAndGet();
            }
        };

        scheduler.start(List.of(task, task, task, task), 5);
        assertTrue(scheduler.isRunning());
        assertThrows(IllegalStateException.class, () -> scheduler.start(List.of(task), 5));

        Awaitility.await()
                .atMost(Duration.ofSeconds(3))
                .until(() -> completed.get() >= 4);

        assertTrue(maxObserved.get() <= 2);

        scheduler.stop();
        assertFalse(scheduler.isRunning());
    }
}
