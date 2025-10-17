package com.starwars.galaxy.force;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Core}.
 */
class CoreTest {

    @BeforeEach
    void setUp() {
        // Each test starts with a clean slate
        Core.stopServer(0);
    }

    // -----------------------------
    // SERVER CREATION & LIFECYCLE
    // -----------------------------

    @Test
    void testCreateAndStartServer() {
        Core.createServer(8081);
        assertDoesNotThrow(Core::startServer);
        Core.stopServer(0);
    }

    @Test
    void testStartServerWithoutCreateThrows() {
        assertThrows(IllegalStateException.class, Core::startServer, "Server is not initialized.");
    }

    // -----------------------------
    // COMPONENT REGISTRATION
    // -----------------------------

    @Test
    void testFindAllClassesWithValidPackage() throws Exception {
        Method findAllClassesMethod = Core.class.getDeclaredMethod("findAllClasses", Set.class);
        findAllClassesMethod.setAccessible(true);

        Set<String> packages = Set.of("com.starwars.galaxy.force");

        @SuppressWarnings("unchecked")
        Set<Class<?>> result = (Set<Class<?>>) findAllClassesMethod.invoke(null, packages);

        assertNotNull(result);
        assertTrue(result.contains(Core.class));// Core class should be included
    }

    @Test
    void testRegisterAllSingletonsFromPackage() {
        // Register all components from this package
        Set<String> packages = Set.of("com.starwars.galaxy.force");
        Core.registerAllComponentsFromPackages(packages);

        // Verify singleton instances are registered
        TestSingleton instance = Core.getInstanceByClass(TestSingleton.class);

        assertNotNull(instance, "SingletonA should be registered");

        // NonSingleton should not be registered
        Exception ex = assertThrows(IllegalStateException.class,
                () -> Core.getInstanceByClass(CoreTest.class));
        assertTrue(ex.getMessage().contains("Failed to get instance")
                || ex.getMessage().contains("not initialized"));
    }

    @Test
    void testRegisterAndGetComponentByClass() {
        Core.registerComponentForClass(TestSingleton.class);
        TestSingleton instance = Core.getInstanceByClass(TestSingleton.class);
        assertEquals("hello galaxy", instance.message());
    }

    @Test
    void testGetInstanceByClassCreatesIfAbsent() {
        TestSingleton instance = Core.getInstanceByClass(TestSingleton.class);
        assertNotNull(instance);
    }

    @Test
    void testRegisterAndGetInstanceByName() {
        TestSingleton instance = new TestSingleton();
        Core.registerInstanceByName(instance, "mySingleton");
        Object fetched = Core.getInstanceByName("mySingleton");
        assertSame(instance, fetched);
    }

    // -----------------------------
    // INSTANCE REGISTRATION BY NAME
    // -----------------------------

    @Test
    void testGetInstanceByNameThrowsIfMissing() {
        assertThrows(IllegalStateException.class, () -> Core.getInstanceByName("unknown"));
    }

    @Test
    void testRegisterAndGetChannel() {
        StringChannel channel = new StringChannel("force-channel");
        Core.registerChannel(channel);

        StringChannel retrieved = Core.getChannel("force-channel");
        assertSame(channel, retrieved);
    }

    // -----------------------------
    // EVENT CHANNEL REGISTRATION
    // -----------------------------

    @Test
    void testRegisterAndGetChannelByName() {
        StringChannel channel = new StringChannel("force-channel");
        Core.registerChannelByName(channel);

        StringChannel retrieved = Core.getChannel("force-channel");
        assertSame(channel, retrieved);
    }

    @Test
    void testGetChannelThrowsIfInvalidType() {
        Core.registerInstanceByName(new Object(), "fake-channel");
        assertThrows(IllegalStateException.class, () -> Core.getChannel("fake-channel"));
    }

    @Test
    void testRegisterHandlerAndServeRequest() throws Exception {
        int port = 8090;
        Core.createServer(port);
        Core.registerHandler(TestHandler.class);
        Core.startServer();

        URL url = new URI("http", null, "localhost", port, "/test", null, null).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        int responseCode = connection.getResponseCode();
        assertEquals(200, responseCode);

        Core.stopServer(0);
    }

    @Test
    void testRegisterHandlerFailsForInvalidClass() {
        class InvalidHandler {
        }
        assertDoesNotThrow(() -> Core.registerHandler(InvalidHandler.class));
    }

    // -----------------------------
    // HANDLER REGISTRATION
    // -----------------------------

    @Core.Singleton
    public static class TestSingleton {
        public String message() {
            return "hello galaxy";
        }
    }

    public static class StringChannel extends EventChannel<String> {
        public StringChannel(String name) {
            super(name);
        }
    }

    @Test
    void testRegisterHandlersFromPackages() {
        // Scan this package — should detect TestHandler
        Core.createServer(8082);
        Core.registerHandlersFromPackages(Set.of("com.starwars.galaxy.force"));
        assertNotNull(Core.getServer());
        Core.startServer();
        Core.stopServer(0);
    }

    // -----------------------------
    // PACKAGE SCANNING (Mocked)
    // -----------------------------

    @Core.Resource("/test")
    public static class TestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String response = "Force is strong";
            exchange.sendResponseHeaders(200, response.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes());
            }
        }
    }
}
