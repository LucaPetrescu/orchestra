package com.prep.orchestra;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class JavaAtomicityTest {

    static int threads = 4;
    static int increments = 100_000;

    @Test
    void increments_are_exactly_as_the_increments() throws InterruptedException {

        AtomicInteger counter = new AtomicInteger();

        Thread[] workers = new Thread[threads];
        for(int i = 0; i < threads; i++) {
            workers[i] = new Thread(() -> {
                for(int j = 0; j < increments; j++) {
                    counter.incrementAndGet();
                }
            });
            workers[i].start();
        }
        for (Thread t : workers) {
            t.join();
        }
        assertEquals(threads * increments, counter.get());
    }

    @Test
    void increments_are_less_than_expected() throws InterruptedException {

        final int[] counter = {0};

        Thread[] workers = new Thread[threads];
        for(int i = 0; i < threads; i++) {
            workers[i] = new Thread(() -> {
                for(int j = 0; j < increments; j++) {
                    counter[0]++;
                }
            });
            workers[i].start();
        }
        for (Thread t : workers) {
            t.join();
        }

        assertTrue(threads * increments > counter[0]);
    }
}
