package org.example.scheduler;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Component
public class PollingScheduler {
    private final ScheduledExecutorService executor;
    private final List<ScheduledFuture<?>> scheduledTasks = new ArrayList<>();
    private boolean running = false;

    public PollingScheduler(ScheduledExecutorService executor) {
        this.executor = executor;
    }

    public synchronized void start(List<Runnable> tasks, long intervalSeconds) {
        if (running) {
            throw new IllegalStateException("Scheduler is already running");
        }
        scheduledTasks.clear();
        for (Runnable task : tasks) {
            ScheduledFuture<?> future = executor.scheduleWithFixedDelay(
                    task, 0, intervalSeconds, TimeUnit.SECONDS
            );
            scheduledTasks.add(future);
        }
        running = true;
    }

    public synchronized void stop() {
        for (ScheduledFuture<?> future : scheduledTasks) {
            future.cancel(true);
        }
        scheduledTasks.clear();
        running = false;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    @PreDestroy
    public void shutdown() {
        stop();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }
}
