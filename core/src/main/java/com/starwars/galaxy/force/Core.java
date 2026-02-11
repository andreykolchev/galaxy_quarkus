package com.starwars.galaxy.force;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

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
 * Episode III — THE FRAMEWORK AWAKENS
 * <p>
 * <p>
 * In the vast expanse of the Galaxy of Java, countless threads and services
 * struggle to communicate and coordinate. Chaos reigns in the absence of
 * a central force to guide them.
 * <p>
 * From the ashes of fragmented libraries arises a singular power — the CORE.
 * <p>
 * With the Force of Virtual Threads and the power of Reflections, it discovers,
 * registers, and awakens components, handlers, and channels across the galaxy.
 * <p>
 * Every singleton, resource, and event channel bends to its will, ensuring that
 * the systems of the galaxy operate in harmony and order.
 * <p>
 * But beware: misuse of reflection or forgotten registration may awaken
 * exceptions from the dark side.
 * <p>
 * ★  ★  ★
 * <p>
 * ********************************************************************************************
 *
 * <p><b>CORE — Episode III: The Framework Awakens</b></p>
 *
 * <p>
 * The <b>Core</b> class is the central orchestrator of the Star Wars Galaxy Framework.
 * It creates and manages an HTTP server, registers components and singletons, discovers
 * annotated classes via Reflections, and manages {@link EventChannel} instances.
 * </p>
 *
 * <p>
 * This class is the backbone of the galaxy, ensuring that HTTP requests reach their
 * intended handlers, events flow across channels, and singleton components are globally accessible.
 * </p>
 *
 * <p><i>"In frameworks, there is balance, but only if the registration is complete."</i></p>
 * <p>
 * ********************************************************************************************
 */
@Slf4j
public class Core {

    /**
     * Registry of all singletons and channels — the central Force of the framework.
     */
    private static final Map<String, Object> REGISTRY = new HashMap<>();

    /**
     * The HTTP server that listens to transmissions from across the galaxy.
     */
    private static HttpServer server;

    /**
     * Creates the HTTP server on the specified port and binds it to a virtual thread executor.
     *
     * @param port the port on which the server will listen for requests.
     */
    public static void createServer(int port) {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        } catch (IOException e) {
            log.error("Failed to create HTTP server on port {}", port, e);
            throw new IllegalStateException("Failed to create server", e);
        }
    }

    /**
     * Starts the HTTP server and begins listening for incoming requests.
     */
    public static void startServer() {
        if (server == null) {
            log.error("Server is not initialized. Call createServer first.");
            throw new IllegalStateException("Server is not initialized.");
        }
        server.start();
        log.info("Server started on port: {}", server.getAddress().getPort());
    }

    /**
     * Stops the HTTP server with an optional delay.
     *
     * @param delaySeconds seconds to wait before forcing the server to stop.
     */
    public static void stopServer(int delaySeconds) {
        if (server != null) {
            server.stop(delaySeconds);
            server = null;
            log.info("Server stopped.");
        }
    }

    /**
     * Retrieves the underlying HTTP server instance managed by the Core framework.
     * <p>
     * This allows direct access to the {@link HttpServer} for advanced operations
     * such as creating additional contexts, modifying executor settings, or
     * performing server-level inspections.
     * </p>
     *
     * @return the {@link HttpServer} instance currently managed by the Core,
     *         or {@code null} if the server has not been created via {@link #createServer(int)}.
     */
    public static HttpServer getServer() {
        return server;
    }

    /**
     * Finds all classes within the specified packages using Reflections.
     *
     * @param packages set of package names to scan.
     * @return set of all discovered classes.
     */
    private static Set<Class<?>> findAllClasses(Set<String> packages) {
        Set<Class<?>> classes = new HashSet<>();
        for (String pkg : packages) {
            Reflections reflections = new Reflections(pkg, Scanners.SubTypes.filterResultsBy(res -> true));
            classes.addAll(reflections.getSubTypesOf(Object.class));
        }
        return classes;
    }

    /**
     * Finds all classes that are potential HTTP handlers within the specified packages.
     *
     * @param packages set of package names to scan.
     * @return set of all discovered handler classes.
     */
    private static Set<Class<?>> findAllHandlerClasses(Set<String> packages) {
        Set<Class<?>> classes = new HashSet<>();
        for (String pkg : packages) {
            Reflections reflections = new Reflections(pkg, Scanners.SubTypes.filterResultsBy(res -> true));
            classes.addAll(reflections.getSubTypesOf(RestHandler.class));
        }
        return classes;
    }

    /**
     * Registers a single HTTP handler annotated with {@link Resource}.
     *
     * @param clazz the handler class to register.
     */
    public static void registerHandler(Class<?> clazz) {
        try {
            if (!(HttpHandler.class.isAssignableFrom(clazz))) {
                throw new IllegalArgumentException("Class " + clazz.getName() + " does not implement HttpHandler");
            }
            HttpHandler handlerInstance = (HttpHandler) clazz.getDeclaredConstructor().newInstance();
            String path = clazz.getAnnotation(Resource.class).value();
            server.createContext(path, handlerInstance);
            log.info("Registered handler for path: {}", path);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            log.error("Failed to register handler: {}", clazz.getName(), e);
        }
    }

    /**
     * Scans and registers all handler classes annotated with {@link Resource} in the specified packages.
     *
     * @param packages set of package names to scan.
     */
    public static void registerHandlersFromPackages(Set<String> packages) {
        for (Class<?> clazz : findAllHandlerClasses(packages)) {
            if (clazz.isAnnotationPresent(Resource.class)) {
                registerHandler(clazz);
            }
        }
    }

    /**
     * Registers a singleton component for the specified class.
     *
     * @param clazz the class to instantiate and register as a singleton.
     * @param <T>   type of the class.
     */
    public static <T> void registerComponentForClass(Class<T> clazz) {
        try {
            T instance = clazz.getDeclaredConstructor().newInstance();
            REGISTRY.put(clazz.getName(), instance);
            log.info("Registered component for class: {}", clazz.getName());
        } catch (ReflectiveOperationException e) {
            log.error("Failed to register component for class: {}", clazz.getName(), e);
            throw new IllegalStateException("Failed to register component for class: " + clazz.getName(), e);
        }
    }

    /**
     * Registers all singleton components from the specified packages.
     *
     * @param packages set of package names to scan.
     */
    public static void registerAllComponentsFromPackages(Set<String> packages) {
        for (Class<?> clazz : findAllClasses(packages)) {
            if (clazz.isAnnotationPresent(Singleton.class)) {
                registerComponentForClass(clazz);
            }
        }
    }

    /**
     * Registers a pre-existing instance with a specific name.
     *
     * @param instance the instance to register.
     * @param name     the name of the instance in the singleton registry.
     */
    public static void registerInstanceByName(Object instance, String name) {
        REGISTRY.put(name, instance);
        log.info("Registered instance: {} by name: {}", instance, name);
    }

    /**
     * Retrieves a singleton instance by class.
     *
     * @param clazz the class of the singleton.
     * @param <T>   type of the singleton.
     * @return the singleton instance.
     */
    public static <T> T getInstanceByClass(Class<T> clazz) {
        val instance = clazz.cast(REGISTRY.get(clazz.getName()));
        if (instance == null) {
            log.error("Failed to get instance by class:{}", clazz.getName());
            throw new IllegalStateException("Failed to get instance by class:" + clazz.getName());
        }
        return instance;
    }

    /**
     * Retrieves a singleton instance by its registered name.
     *
     * @param instanceName the name of the singleton.
     * @return the singleton instance.
     */
    public static Object getInstanceByName(String instanceName) {
        val instance = REGISTRY.get(instanceName);
        if (instance == null) {
            log.error("Failed to get instance by name:{}", instanceName);
            throw new IllegalStateException("Failed to get instance by name:" + instanceName);
        }
        return instance;
    }

    /**
     * Registers an {@link EventChannel} with the singleton registry by its name.
     *
     * @param channel the channel to register.
     * @param <C>     type of EventChannel.
     */
    public static <C extends EventChannel<?>> void registerChannel(C channel) {
        REGISTRY.put(channel.getName(), channel);
        log.info("Registered channel: {}", channel.getName());
    }

    /**
     * Registers an {@link EventChannel} with a custom name.
     *
     * @param channel     the channel to register.
     * @param <C>         type of EventChannel.
     */
    public static <C extends EventChannel<?>> void registerChannelByName(C channel) {
        REGISTRY.put(channel.getName(), channel);
        log.info("Registered channel: {}", channel.getName());
    }

    /**
     * Retrieves a previously registered {@link EventChannel} by name.
     *
     * @param channelName the name of the channel.
     * @param <C>         type of EventChannel.
     * @return the EventChannel instance.
     */
    @SuppressWarnings("unchecked")
    public static <C extends EventChannel<?>> C getChannel(String channelName) {
        Object channel = REGISTRY.get(channelName);
        if (!(channel instanceof EventChannel)) {
            log.error("Failed to get channel: {}", channelName);
            throw new IllegalStateException("Failed to get channel: " + channelName);
        }
        return (C) channel;
    }

    /**
     * Marks a class as a Singleton component.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.TYPE})
    public @interface Singleton {
    }

    /**
     * Marks a class as a Resource (HTTP handler) with a given path.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface Resource {
        String value();
    }
}
