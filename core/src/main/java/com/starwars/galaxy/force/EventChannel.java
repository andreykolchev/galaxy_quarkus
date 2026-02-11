package com.starwars.galaxy.force;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

/**
 * ********************************************************************************************
 * <p>
 * A long time ago in a codebase far, far away...
 * <p>
 * <p>
 * ★ ★ ★
 * <p>
 * S T A R W A R S
 * <p>
 * Episode IV — A NEW THREAD
 * <p>
 * The galaxy is in turmoil once again.
 * <p>
 * Events echo across systems — messages, alerts, and data streams.
 * <p>
 * Amid the chaos, a small but mighty construct arises: the EVENT CHANNEL.
 * <p>
 * Wielding the mysterious power of the Virtual Thread Force, it ensures that
 * every message finds its listener, and no event is lost to the void.
 * <p>
 * As developers across the galaxy struggle with concurrency, one class stands
 * as a beacon of order in the queueing storm.
 * <p>
 * May your listeners be strong and your threads never be blocked.
 * <p>
 * <p>
 * ★ ★ ★
 * <p>
 * ********************************************************************************************
 *
 * <p>
 * <b>EventChannel — Episode IV: A New Thread</b></p>
 *
 * <p>
 * The <b>EventChannel</b> serves as a simple, reliable hub for dispatching and
 * processing asynchronous events across the galaxy of Java systems. It employs
 * a <code>BlockingQueue</code> for message storage and a
 * <code>CopyOnWriteArrayList</code> of listeners for safe concurrent handling.
 * </p>
 *
 * <p>
 * Messages are published into the queue using {@link #publish(Object)} and are
 * consumed in a separate virtual thread, invoking each listener that has
 * subscribed through {@link #addListener(Consumer)}.
 * </p>
 *
 * <p>
 * When the battle is over, {@link #stop()} halts event processing, allowing
 * your system to rest in peace — until the next awakening.
 * </p>
 *
 * <p>
 * <i>“In threads, there is truth.” — Master Yava</i></p>
 *
 * @param <T> The type of message transmitted through the Force (and this
 * channel).
 * <p>
 *            ********************************************************************************************
 */
public class EventChannel<T> {

    /**
     * The name of this channel — its galactic callsign.
     */
    private final String name;

    private final Thread processingThread;

    /**
     * The sacred message queue, where all transmissions await delivery.
     */
    private final BlockingQueue<T> queue = new LinkedBlockingQueue<>();

    /**
     * The Jedi Council of listeners — wise, thread-safe, and ever alert.
     */
    private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();

    /**
     * The pulse of the Force — when false, the galaxy goes silent.
     */
    private volatile boolean running = true;

    /**
     * Constructs a new EventChannel and awakens a virtual thread to handle
     * incoming transmissions from across the stars.
     *
     * @param name the channel’s identity in the galactic namespace.
     */
    public EventChannel(String name) {
        this.name = name;
        this.processingThread = Thread.startVirtualThread(() -> process());
    }

    /**
     * Adds a listener to the council — one who shall feel the presence of the
     * Force (and incoming messages).
     *
     * @param listener the listener who wishes to sense future events.
     */
    public void addListener(Consumer<T> listener) {
        listeners.add(listener);
    }

    /**
     * Publishes a message into the EventChannel.
     *
     * <p>
     * Like a transmission from a rebel base, it will traverse the queue until
     * it is received by all who are listening.
     * </p>
     *
     * @param message the message to be transmitted across the system.
     */
    public void publish(T message) {
        try {
            queue.put(message);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * The eternal loop of the EventChannel.
     *
     * <p>
     * As long as the Force flows (i.e., {@code running == true}), messages are
     * taken from the queue and broadcast to all listeners.
     * </p>
     */
    public void process() {
        try {
            while (running) {
                T message = queue.take();
                for (Consumer<T> listener : listeners) {
                    listener.accept(message);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Shuts down the EventChannel, letting the Force rest.
     *
     * <p>
     * Once called, no new messages will be processed. The galaxy falls silent.
     * </p>
     */
    public void stop() {
        running = false;
        this.processingThread.interrupt(); // Wake up blocked thread
    }

    /**
     * Returns the name of this channel.
     *
     * @return the galactic callsign of this EventChannel.
     */
    public String getName() {
        return name;
    }
}
