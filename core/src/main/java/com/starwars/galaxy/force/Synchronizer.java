package com.starwars.galaxy.force;

import java.util.Map;
import java.util.concurrent.*;

/**
 * ********************************************************************************************
 * <p>
 * A long time ago in a codebase far, far away...
 * <p>
 * <p>
 * ★  ★  ★
 * <p>
 * S T A R   W A R S
 * <p>
 * Episode V — THE SYNCHRONIZER STRIKES BACK
 * <p>
 * <p>
 * The galaxy stands on the brink of deadlocks and data races.
 * <p>
 * Threads cry out across the void, each awaiting a signal that may never come.
 * <p>
 * In these dark times, the wise engineers of the Rebellion have forged a tool —
 * <p>
 * THE SYNCHRONIZER.
 * <p>
 * Using the ancient arts of Completable Futures and the TimeUnit Force, it brings
 * balance to asynchronous chaos, allowing distant threads to await values with hope.
 * <p>
 * <p>
 * But beware, young Padawan — for timeouts are the dark side’s whisper.
 * <p>
 * Only patience, clarity, and exception handling can save you.
 * <p>
 * <p>
 * ★  ★  ★
 * <p>
 * ********************************************************************************************
 *
 * <p><b>Synchronizer — Episode V: The Synchronizer Strikes Back</b></p>
 *
 * <p>
 * The <b>Synchronizer</b> coordinates the delicate balance between awaiting threads
 * and the timely delivery of values across the system.
 * </p>
 *
 * <p>
 * When a thread calls {@link #awaitValue(Object)}, it enters a meditative state,
 * awaiting the completion of its assigned key’s value. Another may later invoke
 * {@link #completeValue(Object, Object)}, bringing fulfillment to the waiting future.
 * </p>
 *
 * <p>
 * Each key represents a unique path through the Force — once completed or timed out,
 * the entry is removed from the map, leaving no trace in the galaxy.
 * </p>
 *
 * <p>
 * If too much time passes without enlightenment, a {@link TimeoutExceptionWrapper}
 * emerges from the shadows, signaling that the awaited value is lost to the dark side.
 * </p>
 *
 * <p><i>“Patience you must have, my young thread.” — Master Concurrentius</i></p>
 *
 * @param <K> The key type — representing an event, signal, or destiny in the system.
 * @param <V> The value type — the fulfillment that completes the waiting thread’s journey.
 *            <p>
 *            ********************************************************************************************
 */
public class Synchronizer<K, V> {

    /**
     * The sacred map of pending futures — where hopes and awaits are stored.
     */
    private final ConcurrentHashMap<K, CompletableFuture<V>> pending = new ConcurrentHashMap<>();

    /**
     * The maximum time one may wait before the Force grows weary.
     */
    private final long timeoutSeconds;

    private final ConcurrentHashMap<K, Long> timestamps = new ConcurrentHashMap<>();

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
        this.timeoutSeconds = timeoutSeconds;
        //Background cleanup that automatically removes old entries.
        try (ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor()) {
            cleaner.scheduleAtFixedRate(this::cleanupOrphans, timeoutSeconds, timeoutSeconds, TimeUnit.SECONDS);
        }
    }

    // Internal helper: returns existing or new CompletableFuture
    private CompletableFuture<V> getFuture(K key) {
        timestamps.putIfAbsent(key, System.currentTimeMillis());
        return pending.computeIfAbsent(key, _ -> new CompletableFuture<>());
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
            V value = getFuture(key).get(timeoutSeconds, TimeUnit.SECONDS);
            pending.remove(key);
            timestamps.remove(key);
            return value;
        } catch (TimeoutException e) {
            pending.remove(key);
            timestamps.remove(key);
            throw new TimeoutExceptionWrapper("Timeout waiting for key: " + key, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Thread interrupted while waiting for key: " + key, e);
        } catch (ExecutionException e) {
            pending.remove(key);
            timestamps.remove(key);
            throw new IllegalStateException("Error while waiting for key: " + key, e);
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
     * @param value the value to fulfill the waiting thread’s destiny.
     */
    public void completeValue(K key, V value) {
        getFuture(key).complete(value);
        pending.remove(key);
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