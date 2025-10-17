package com.starwars.galaxy.utils;

import java.time.Duration;
import java.util.function.BooleanSupplier;

public class WaitUtils {

    private WaitUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Waits until the given condition is true or the timeout is reached.
     *
     * @param condition the condition to check
     * @param timeout   maximum time to wait
     * @param interval  time between checks
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    public static void awaitUntil(BooleanSupplier condition, Duration timeout, Duration interval) {
        long timeoutMillis = timeout.toMillis();
        long intervalMillis = interval.toMillis();
        long startTime = System.currentTimeMillis();

        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() - startTime > timeoutMillis) {
                throw new IllegalStateException("Timeout waiting for condition");
            }
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupt status
                throw new IllegalStateException("Thread was interrupted during await", e);
            }
        }
    }

    /**
     * Overload with default polling interval of 100ms.
     */
    public static void awaitUntil(BooleanSupplier condition, Duration timeout) {
        awaitUntil(condition, timeout, Duration.ofMillis(100));
    }

    /**
     * Simple sleep for a given duration.
     *
     * @param interval Duration to sleep
     */
    public static void await(Duration interval) {
        try {
            Thread.sleep(interval.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Preserve interrupt status
            throw new IllegalStateException("Thread was interrupted during await", e);
        }
    }
}
