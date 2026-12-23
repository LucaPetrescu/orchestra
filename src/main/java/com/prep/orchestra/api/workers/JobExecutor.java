package com.prep.orchestra.api.workers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class JobExecutor {

    public static final int POOL_SIZE = 20;
    public static final int QUEUE_CAPACITY = 100;
    public static final TimeUnit TIME_UNIT = TimeUnit.SECONDS;

    private static final long FORCE_WAIT_SECONDS = 2;

    private final ThreadPoolExecutor executor;

    public JobExecutor() {
        this.executor = new ThreadPoolExecutor(
                POOL_SIZE,
                POOL_SIZE,
                60L,
                TIME_UNIT,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                Thread.ofPlatform().name("orchestra-worker-", 1).daemon(false).factory(),
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    public void execute(Runnable task) {
        executor.execute(task);
    }

    public int queuedCount() {
        return executor.getQueue().size();
    }

    public ShutdownResult shutdown(long grace) {
        executor.shutdown();

        List<Runnable> notStarted = new ArrayList<>();
        executor.getQueue().drainTo(notStarted);

        try {
            if (!executor.awaitTermination(grace, TIME_UNIT)) {   // only in-flight remains to drain
                executor.shutdownNow();                           // force: interrupt
                executor.awaitTermination(FORCE_WAIT_SECONDS, TIME_UNIT);
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        return new ShutdownResult(executor.isTerminated(), notStarted);
    }

}
