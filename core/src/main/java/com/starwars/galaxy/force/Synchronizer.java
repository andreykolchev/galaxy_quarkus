package com.starwars.galaxy.force;

import java.util.Map;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Synchronizer<K, V> implements AutoCloseable {

    private static final Logger LOGGER = Logger.getLogger(Synchronizer.class.getName());

    /**
     * The sacred map of pending futures — where hopes and awaits are stored.
     */
    private final ConcurrentHashMap<K, CompletableFuture<V>> pending = new ConcurrentHashMap<>();

    /**
     * The maximum time one may wait before the Force grows weary.
     */
    private final long timeoutSeconds;

    private final ConcurrentHashMap<K, Long> timestamps = new ConcurrentHashMap<>();

    private final ScheduledExecutorService cleaner;

    /**
     * Constructs a Synchronizer with a default 30-second timeout —
     * long enough for most transmissions to reach the Rebel base.
     */
    public Synchronizer() {
        this(30); // default 30s timeout
    }

    /**
     * Constructs a Synchronizer with a custom timeout.
     *
     * @param timeoutSeconds the number of seconds before the awaiting thread
     *                       succumbs to the dark side of the TimeoutException.
     */
    public Synchronizer(long timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("timeoutSeconds must be positive");
        }
        this.timeoutSeconds = timeoutSeconds;
        //Background cleanup that automatically removes old entries.
        this.cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "synchronizer-cleanup");
            t.setDaemon(true);
            return t;
        });
        cleaner.scheduleAtFixedRate(this::cleanupOrphans, timeoutSeconds, timeoutSeconds, TimeUnit.SECONDS);
    }

    // Internal helper: returns existing or new CompletableFuture
    private CompletableFuture<V> getFuture(K key) {
        timestamps.putIfAbsent(key, System.currentTimeMillis());
        return pending.computeIfAbsent(key, e -> new CompletableFuture<>());
    }

    /**
     * Waits for a value associated with the given key.
     *
     * <p>
     * The calling thread will meditate in stillness until either:
     * <ul>
     *   <li>The awaited value is completed via {@link #completeValue(Object, Object)}</li>
     *   <li>The timeout expires, casting the thread into exception</li>
     * </ul>
     * </p>
     *
     * <p>
     * Once the event completes — whether through success, timeout, or failure —
     * the key is removed from the galaxy map to preserve balance.
     * </p>
     *
     * @param key the key whose value is awaited across the stars.
     * @return the awaited value, if it arrives in time.
     * @throws TimeoutExceptionWrapper if the Force grows silent for too long.
     * @throws IllegalStateException   if the wait is interrupted or fails.
     */
    public V awaitValue(K key) {
        try {
            return getFuture(key).get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            throw new TimeoutExceptionWrapper("Timeout waiting for key: " + key, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrupted while waiting for key: " + key, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Error while waiting for key: " + key, e);
        } finally {
            pending.remove(key);
            timestamps.remove(key);
        }
    }

    /**
     * Completes the future for the given key with the provided value.
     *
     * <p>
     * If no one is waiting, the value is still completed instantly —
     * for the Force works in mysterious and asynchronous ways.
     * </p>
     *
     * @param key   the key that identifies the awaiting future.
     * @param value the value to fulfill the waiting thread's destiny.
     */
    public void completeValue(K key, V value) {
        getFuture(key).complete(value);
    }

    /**
     * Clears all pending entries from the Synchronizer.
     *
     * <p>
     * Use with caution — for it wipes the memory of all awaiting futures.
     * </p>
     */
    public void clear() {
        pending.clear();
        timestamps.clear();
    }

    /**
     * Cleans up orphaned or long-forgotten futures from the pending map.
     **/
    private void cleanupOrphans() {
        try {
            long now = System.currentTimeMillis();
            long ttlMillis = TimeUnit.SECONDS.toMillis(timeoutSeconds * 2); // allow a bit longer grace period

            for (Map.Entry<K, Long> entry : timestamps.entrySet()) {
                if (now - entry.getValue() > ttlMillis) {
                    K key = entry.getKey();
                    CompletableFuture<V> f = pending.remove(key);
                    timestamps.remove(key);
                    if (f != null && !f.isDone()) {
                        f.completeExceptionally(new TimeoutException("Expired due to TTL cleanup for key: " + key));
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error during orphan cleanup", e);
        }
    }

    /**
     * Shuts down the background cleanup executor.
     */
    @Override
    public void close() {
        cleaner.shutdownNow();
    }

    /**
     * A custom runtime exception that arises when the wait grows too long.
     *
     * <p>
     * It is a whisper from the dark side — a sign that time itself
     * has abandoned your operation.
     * </p>
     */
    public static class TimeoutExceptionWrapper extends RuntimeException {
        /**
         * Constructs a new TimeoutExceptionWrapper with the given message and cause.
         *
         * @param message a message describing the lost hope.
         * @param cause   the underlying TimeoutException, if any.
         */
        public TimeoutExceptionWrapper(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
