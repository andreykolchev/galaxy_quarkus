package com.starwars.galaxy.utils;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaitUtilsTest {

    @Test
    void testAwaitSimple() {
        long start = System.currentTimeMillis();
        Duration waitTime = Duration.ofMillis(100);

        WaitUtils.await(waitTime);

        long elapsed = System.currentTimeMillis() - start;
        assertTrue(elapsed >= waitTime.toMillis(), "Elapsed time should be at least the wait time");
    }

    @Test
    void testAwaitUntilConditionMet() {
        AtomicBoolean condition = new AtomicBoolean(false);

        // In a separate thread, set the condition after 300ms
        new Thread(() -> {
            WaitUtils.await(Duration.ofMillis(100));
            condition.set(true);
        }).start();

        // Wait until the condition becomes true, with a timeout of 1 second
        WaitUtils.awaitUntil(condition::get, Duration.ofSeconds(1));

        assertTrue(condition.get(), "Condition should be true");
    }

    @Test
    void testAwaitUntilTimeout() {
        AtomicBoolean condition = new AtomicBoolean(false);
        try {
            WaitUtils.awaitUntil(condition::get, Duration.ofMillis(100), Duration.ofMillis(50));

        } catch (IllegalStateException e) {
            assertEquals("Timeout waiting for condition", e.getMessage());
        }
    }
}