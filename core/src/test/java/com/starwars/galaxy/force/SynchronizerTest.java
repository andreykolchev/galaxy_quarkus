package com.starwars.galaxy.force;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.*;

import static com.starwars.galaxy.utils.WaitUtils.await;
import static org.junit.jupiter.api.Assertions.*;

class SynchronizerTest {

    @Test
    void testAwaitValueCompletesSuccessfully() {
        Synchronizer<String, String> synchronizer = new Synchronizer<>(5);
        String key = "hope";
        String value = "rebellion";

        // Complete the value in another thread
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
        try {
            executor.schedule(() -> synchronizer.completeValue(key, value), 500, TimeUnit.MILLISECONDS);

            String result = synchronizer.awaitValue(key);
            assertEquals(value, result, "The awaited value should match the completed value");
        } finally {
            executor.shutdownNow();
            synchronizer.close();
        }
    }

    @Test
    void testAwaitValueTimeout() {
        try (Synchronizer<String, String> synchronizer = new Synchronizer<>(1)) {
            String key = "darkside";

            long start = System.currentTimeMillis();
            Synchronizer.TimeoutExceptionWrapper exception = assertThrows(
                    Synchronizer.TimeoutExceptionWrapper.class,
                    () -> synchronizer.awaitValue(key),
                    "Should throw TimeoutExceptionWrapper if not completed in time"
            );
            long duration = System.currentTimeMillis() - start;

            assertTrue(duration >= 1000, "Timeout should respect the specified timeoutSeconds");
            assertTrue(exception.getMessage().contains(key), "Exception message should contain the key");
        }
    }

    @Test
    void testClearRemovesPendingFutures() {
        try (Synchronizer<String, String> synchronizer = new Synchronizer<>(1)) {
            String key = "galaxy";

            ExecutorService executor = Executors.newSingleThreadExecutor();
            try {
                executor.submit(() -> synchronizer.awaitValue(key));
                await(Duration.ofMillis(200)); // ensure the thread is waiting

                synchronizer.clear();

                // After clearing, awaiting the same key should throw timeout quickly
                Synchronizer.TimeoutExceptionWrapper exception = assertThrows(
                        Synchronizer.TimeoutExceptionWrapper.class,
                        () -> synchronizer.awaitValue(key)
                );
                assertTrue(exception.getMessage().contains(key));
            } finally {
                executor.shutdownNow();
            }
        }
    }

    @Test
    void testInterruptedAwaitValue() throws InterruptedException {
        try (Synchronizer<String, String> synchronizer = new Synchronizer<>(1)) {
            String key = "jedi";

            Thread thread = new Thread(() -> {
                IllegalStateException exception = assertThrows(IllegalStateException.class, () -> synchronizer.awaitValue(key));
                assertTrue(exception.getMessage().contains(key));
            });

            thread.start();
            await(Duration.ofMillis(200)); // ensure the thread is waiting
            thread.interrupt();
            thread.join();
        }
    }

    @Test
    void testCompleteBeforeAwait() {
        try (Synchronizer<String, String> synchronizer = new Synchronizer<>(5)) {
            String key = "force";
            String value = "balance";

            // Complete the value before anyone is waiting
            synchronizer.completeValue(key, value);

            // Now await — should return immediately with the completed value
            String result = synchronizer.awaitValue(key);
            assertEquals(value, result, "awaitValue should return the value even if completeValue was called first");
        }
    }

    @Test
    void testInvalidTimeoutThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Synchronizer<>(0));
        assertThrows(IllegalArgumentException.class, () -> new Synchronizer<>(-1));
    }
}
