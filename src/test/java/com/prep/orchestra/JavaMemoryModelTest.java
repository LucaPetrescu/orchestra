package com.prep.orchestra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class JavaMemoryModelTest {

    private static boolean plainStop;
    private static volatile boolean volatileStop;

    @BeforeEach
    void reset() {
        plainStop = false;
        volatileStop = false;
    }

    @Test
    void happens_before_without_volatile_test() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        AtomicBoolean sawStop = new AtomicBoolean(false);

        Thread t = new Thread(() -> {
            started.countDown();
            while (!volatileStop) { }       // tight spin, same as the demo
            sawStop.set(true);
        });
        t.setDaemon(true);
        t.start();

        assertTrue(started.await(2, TimeUnit.SECONDS));
        Thread.sleep(300);                  // let the JIT compile the loop (not sync)
        volatileStop = true;

        t.join(2000);

        assertFalse(t.isAlive(), "volatile write must be visible to the spinner");
        assertTrue(sawStop.get());
    }

    @Test
    void non_volatile_flag_may_never_be_seen() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        AtomicBoolean sawStop = new AtomicBoolean(false);

        Thread t = new Thread(() -> {
            started.countDown();
            while (!plainStop) { }          // read may be hoisted by the JIT
            sawStop.set(true);
        });
        t.setDaemon(true);
        t.start();

        assertTrue(started.await(2, TimeUnit.SECONDS));
        Thread.sleep(300);
        plainStop = true;

        t.join(2000);

        // DEMONSTRATION ONLY — no assertion about stuckness is possible:
        // the JMM permits BOTH outcomes, so this test passes either way.
        System.out.println(t.isAlive()
                ? "non-volatile: STUCK - never saw the write (allowed)"
                : "non-volatile: saw the write (also allowed - run it again)");
    }

}
