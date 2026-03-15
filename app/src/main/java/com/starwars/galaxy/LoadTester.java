package com.starwars.galaxy;

import com.sun.management.OperatingSystemMXBean;
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import javax.management.MBeanServerConnection;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static com.starwars.galaxy.utils.WaitUtils.await;

public class LoadTester {

    private static final int MIN_RPS = 100;
    private static final int MAX_RPS = 1000;
    private static final int STEP_RPS = 50;
    private static final String TARGET_MAIN_CLASS = "app/target/quarkus-app/quarkus-run.jar";
    private static final String TARGET_URL = "http://localhost:8080/joda/access";
    private static final String JSON_BODY = """
            {
              "jediId": "obiwan",
              "holocronId": "sith_artifacts"
            }
            """;

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final HttpRequest REQUEST = HttpRequest.newBuilder()
            .uri(URI.create(TARGET_URL))
            .timeout(Duration.ofSeconds(5))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(JSON_BODY))
            .build();

    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    public static void main(String[] args) throws Exception {
        System.out.println("Starting load test with RPS ramping from " + MIN_RPS + " to " + MAX_RPS);


        try (JMXConnector jmxConnector = attachToTargetJvm()) { // Attach to target JVM once
            MBeanServerConnection mBeanServerConnection = jmxConnector.getMBeanServerConnection();

            // Build ramp-up and ramp-down RPS sequence
            List<Integer> rpsSequence = new ArrayList<>();
            for (int rps = MIN_RPS; rps <= MAX_RPS; rps += STEP_RPS) rpsSequence.add(rps);
            for (int rps = MAX_RPS - STEP_RPS; rps >= MIN_RPS; rps -= STEP_RPS) rpsSequence.add(rps);

            int stepCount = 1;
            for (int currentRps : rpsSequence) {
                AtomicInteger errorCount = new AtomicInteger(0);
                List<Long> responseTimes = Collections.synchronizedList(new ArrayList<>());
                List<CompletableFuture<?>> futures = new ArrayList<>();

                // Schedule requests using virtual threads
                for (int i = 0; i < currentRps; i++) {
                    long delay = (i * 1000L) / currentRps;
                    futures.add(scheduleRequest(responseTimes, errorCount, delay));
                }

                // Wait for all requests of this batch to complete
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

                System.out.println("\n--- Step " + stepCount + " (" + currentRps + " RPS) ---");
                printMetrics(currentRps, responseTimes, errorCount);
                printCpuAndMemory(mBeanServerConnection);
                stepCount++;
            }
        } finally {
            EXECUTOR.shutdown();
        }
        System.out.println("Load test completed!");
    }

    private static CompletableFuture<Void> scheduleRequest(
            List<Long> responseTimes,
            AtomicInteger errorCount,
            long delayMs
    ) {
        return CompletableFuture.runAsync(() -> {
            try {
                if (delayMs > 0) await(Duration.ofMillis(delayMs)); // delay before sending
                Instant start = Instant.now();
                CLIENT.sendAsync(REQUEST, HttpResponse.BodyHandlers.ofString())
                        .whenComplete((resp, ex) -> {
                            long duration = Duration.between(start, Instant.now()).toNanos();
                            responseTimes.add(duration);
                            if (ex != null || resp.statusCode() >= 400) {
                                errorCount.incrementAndGet();
                            }
                        }).join();
            } catch (Exception e) {
                errorCount.incrementAndGet();
            }
        }, EXECUTOR);
    }

    private static JMXConnector attachToTargetJvm() throws Exception {
        List<VirtualMachineDescriptor> vms = VirtualMachine.list();
        VirtualMachineDescriptor targetVmDesc = vms.stream()
                .filter(v -> v.displayName().contains(TARGET_MAIN_CLASS))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Target JVM not found"));

        VirtualMachine vm = VirtualMachine.attach(targetVmDesc.id());
        Properties agentProps = vm.getAgentProperties();
        String connectorAddress = agentProps.getProperty("com.sun.management.jmxremote.localConnectorAddress");

        if (connectorAddress == null) {
            connectorAddress = vm.startLocalManagementAgent();
        }

        if (connectorAddress == null) throw new RuntimeException("Failed to obtain JMX connector address");

        JMXConnector connector = JMXConnectorFactory.connect(new JMXServiceURL(connectorAddress));
        vm.detach();
        return connector;
    }

    private static void printMetrics(int requestsNumber, List<Long> responseTimes, AtomicInteger errorCount) {
        Long max = responseTimes.stream().mapToLong(Long::longValue).max().orElse(0L);
        Long min = responseTimes.stream().mapToLong(Long::longValue).min().orElse(0L);
        Double avg = responseTimes.stream().mapToLong(Long::longValue).average().orElse(0L);
        Double errorPercentage = (errorCount.get() * 100.0) / requestsNumber;

        System.out.println(String.format("  Min resp. ns: %d ms: %d", min, min / 1000000));
        System.out.println(String.format("  Max resp. ns: %d ms: %d", max, max / 1000000));
        System.out.println(String.format("  Avg resp. ns: %.0f ms: %.3f", avg, avg / 1000000));
        System.out.println("  Error %: " + String.format("%.2f", errorPercentage));
    }

    private static void printCpuAndMemory(MBeanServerConnection mbsc) throws Exception {
        MemoryMXBean memoryBean = ManagementFactory.newPlatformMXBeanProxy(
                mbsc,
                ManagementFactory.MEMORY_MXBEAN_NAME,
                MemoryMXBean.class
        );
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        System.out.println("  Heap used: " + heap.getUsed() / (1024 * 1024) + " MB");

        OperatingSystemMXBean osBean = ManagementFactory.newPlatformMXBeanProxy(
                mbsc,
                ManagementFactory.OPERATING_SYSTEM_MXBEAN_NAME,
                OperatingSystemMXBean.class
        );
        double cpuLoad = osBean.getProcessCpuLoad();
        if (cpuLoad >= 0)
            System.out.println("  CPU load %: " + String.format("%.2f", cpuLoad * 100));
        else
            System.out.println("  CPU load not available yet");
    }
}
