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
        Executors.newSingleThreadScheduledExecutor()
                .schedule(() -> synchronizer.completeValue(key, value), 500, TimeUnit.MILLISECONDS);

        String result = synchronizer.awaitValue(key);
        assertEquals(value, result, "The awaited value should match the completed value");
    }

    @Test
    void testAwaitValueTimeout() {
        Synchronizer<String, String> synchronizer = new Synchronizer<>(1);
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

    @Test
    void testClearRemovesPendingFutures() {
        Synchronizer<String, String> synchronizer = new Synchronizer<>(1);
        String key = "galaxy";

        Executors.newSingleThreadExecutor().submit(() -> synchronizer.awaitValue(key));

        synchronizer.clear();

        // After clearing, awaiting the same key should throw timeout quickly
        Synchronizer.TimeoutExceptionWrapper exception = assertThrows(
                Synchronizer.TimeoutExceptionWrapper.class,
                () -> synchronizer.awaitValue(key)
        );
        assertTrue(exception.getMessage().contains(key));
    }

    @Test
    void testInterruptedAwaitValue() throws InterruptedException {
        Synchronizer<String, String> synchronizer = new Synchronizer<>(1);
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