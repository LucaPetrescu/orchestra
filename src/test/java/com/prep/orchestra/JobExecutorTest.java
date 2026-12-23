package com.prep.orchestra;

import com.prep.orchestra.api.workers.JobExecutor;
import com.prep.orchestra.api.workers.ShutdownResult;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class JobExecutorTest {

    private static final long WAIT_SECONDS = 5;

    @Test
    void accepts_120_then_rejects_121st_and_names_threads() throws Exception {
        JobExecutor pool = new JobExecutor();

        CountDownLatch started = new CountDownLatch(20);
        CountDownLatch release = new CountDownLatch(1);
        Set<String> names = ConcurrentHashMap.newKeySet();

        Runnable blocker = () -> {
            names.add(Thread.currentThread().getName());
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        for (int i = 0; i < 20; i++) {
            pool.execute(blocker);
        }
        assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));

        for (int i = 0; i < 100; i++) {
            pool.execute(() -> {});
        }
        assertEquals(100, pool.queuedCount());

        assertThrows(RejectedExecutionException.class, () -> pool.execute(() -> {}));
        assertTrue(names.stream().allMatch(n -> n.startsWith("orchestra-worker-")));

        release.countDown();
        assertTrue(pool.shutdown(WAIT_SECONDS).isTerminated());
    }

    @Test
    void shutdown_drains_running_work_before_returning() throws Exception {
        JobExecutor pool = new JobExecutor();

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean completed = new AtomicBoolean();

        pool.execute(() -> {
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            completed.set(true);
        });
        assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));

        CompletableFuture<ShutdownResult> shutdown =
                CompletableFuture.supplyAsync(() -> pool.shutdown(WAIT_SECONDS));

        assertFalse(shutdown.isDone(), "shutdown must wait for the running task");
        assertFalse(completed.get());

        release.countDown();
        ShutdownResult result = shutdown.get(WAIT_SECONDS, TimeUnit.SECONDS);

        assertTrue(completed.get(), "running task must finish normally");
        assertTrue(result.isTerminated());
        assertTrue(result.notStarted().isEmpty());
    }

    @Test
    void shutdown_returns_queued_tasks_without_starting_them() throws Exception {
        JobExecutor pool = new JobExecutor();

        CountDownLatch started = new CountDownLatch(20);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger queuedRan = new AtomicInteger();

        Runnable blocker = () -> {
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        for (int i = 0; i < 20; i++) {
            pool.execute(blocker);
        }
        assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));

        for (int i = 0; i < 100; i++) {
            pool.execute(queuedRan::incrementAndGet);
        }
        assertEquals(100, pool.queuedCount());

        CompletableFuture<ShutdownResult> shutdown =
                CompletableFuture.supplyAsync(() -> pool.shutdown(WAIT_SECONDS));

        // workers are all blocked, so the queue can only empty via shutdown's drain
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (pool.queuedCount() > 0 && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        assertEquals(0, pool.queuedCount(), "shutdown should drain the queue");

        release.countDown();
        ShutdownResult result = shutdown.get(WAIT_SECONDS, TimeUnit.SECONDS);

        assertTrue(result.isTerminated());
        assertEquals(0, queuedRan.get(), "queued tasks must not start during shutdown");
        assertEquals(100, result.notStarted().size());
    }

    @Test
    void shutdown_forces_after_grace_when_task_ignores_interrupt() throws Exception {
        JobExecutor pool = new JobExecutor();

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch stopped = new CountDownLatch(1);
        AtomicBoolean stop = new AtomicBoolean();

        pool.execute(() -> {
            started.countDown();
            while (!stop.get()) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ignored) {
                    // deliberately non-cooperative: keep running until told to stop
                }
            }
            stopped.countDown();
        });
        assertTrue(started.await(WAIT_SECONDS, TimeUnit.SECONDS));

        ShutdownResult result = pool.shutdown(1);   // 1 s grace + 2 s force window

        assertFalse(result.isTerminated(), "non-cooperative task must not be reported as drained");

        stop.set(true);
        assertTrue(stopped.await(WAIT_SECONDS, TimeUnit.SECONDS)); // let the non-daemon worker exit
    }

    @Test
    void execute_after_shutdown_is_rejected() {
        JobExecutor pool = new JobExecutor();

        assertTrue(pool.shutdown(1).isTerminated());
        assertThrows(RejectedExecutionException.class, () -> pool.execute(() -> {}));
    }
}
