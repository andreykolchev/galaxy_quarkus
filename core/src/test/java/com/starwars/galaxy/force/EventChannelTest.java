package com.starwars.galaxy.force;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class EventChannelTest {

    private EventChannel<String> channel;

    @AfterEach
    void tearDown() {
        if (channel != null) {
            channel.stop();
        }
    }

    @Test
    void testChannelName() {
        channel = new EventChannel<>("RebelChannel");
        assertEquals("RebelChannel", channel.getName());
    }

    @Test
    void testSingleListenerReceivesMessage() throws InterruptedException {
        channel = new EventChannel<>("TestChannel");
        CountDownLatch latch = new CountDownLatch(1);

        channel.addListener(msg -> {
            assertEquals("Hello, Jedi!", msg);
            latch.countDown();
        });

        channel.publish("Hello, Jedi!");

        assertTrue(latch.await(1, TimeUnit.SECONDS), "Listener did not receive the message in time");
        assertEquals(0, latch.getCount());
    }

    @Test
    void testMultipleListenersReceiveMessage() throws InterruptedException {
        channel = new EventChannel<>("MultiListenerChannel");
        CountDownLatch latch = new CountDownLatch(2);

        channel.addListener(msg -> {
            assertEquals("Use the Force", msg);
            latch.countDown();
        });
        channel.addListener(msg -> {
            assertEquals("Use the Force", msg);
            latch.countDown();
        });

        channel.publish("Use the Force");
        assertTrue(latch.await(1, TimeUnit.SECONDS), "Not all listeners received the message");
        assertEquals(0, latch.getCount());
    }
}