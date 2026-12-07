package io.github.retrooper.packetevents.it;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LivePaperIntegrationTest {

    private static final Path PAPER_JAR = Path.of(System.getProperty("pe.paperJar"));
    private static final Path VELOCITY_JAR = Path.of(System.getProperty("pe.velocityJar"));
    private static final Path TEST_PLUGIN_JAR = Path.of(System.getProperty("pe.testPluginJar"));
    private static final ArtifactDownloader DOWNLOADER = new ArtifactDownloader(
            Path.of(System.getProperty("pe.cacheDir", ".gradle/integration-cache")));

    static Stream<String> mcVersions() {
        String prop = System.getProperty("pe.mcVersions", "1.21.11,26.1.2,26.2,26.3,26.4-rc-2");
        return Arrays.stream(prop.split(",")).map(String::trim).filter(s -> !s.isEmpty());
    }

    @ParameterizedTest
    @MethodSource("mcVersions")
    @DisplayName("Live Paper server boots PacketEvents, sends full builder battery, and intercepts client packets")
    public void testLivePaperNative(String mcVersion) throws Exception {
        Path serverJar = DOWNLOADER.downloadPaper(mcVersion);
        try (PaperServerHandle server = PaperServerHandle.start(mcVersion, serverJar, List.of())) {
            server.awaitLog("Done (", Duration.ofSeconds(90));
            assertTrue(server.hasLog("[PE-IT] BOOT_OK"),
                    "Test plugin failed to boot cleanly:\n" + server.tailLogs());

            String baseMcVersion = mcVersion.contains("-") ? mcVersion.substring(0, mcVersion.indexOf('-')) : mcVersion;
            String expectedPeVersion = "V_" + baseMcVersion.replace('.', '_');
            assertTrue(server.hasLog("serverVersion=" + expectedPeVersion),
                    "Expected detected serverVersion=" + expectedPeVersion + " in logs:\n" + server.tailLogs());
            assertTrue(server.hasLog("initialized=true"),
                    "PacketEvents was not initialized:\n" + server.tailLogs());

            runClientScenario(server, mcVersion, "NativeBot");
            assertNoServerErrors(server);
        }
    }

    @Test
    @DisplayName("Live Paper 26.3 + ViaVersion + ViaBackwards handles 1.21.11 and 26.2 clients cleanly")
    public void testLivePaper263ViaBackwards() throws Exception {
        if ("false".equalsIgnoreCase(System.getProperty("pe.includeVia", "true"))) {
            return;
        }
        Path serverJar = DOWNLOADER.downloadPaper("26.3");
        Path viaVersion = DOWNLOADER.downloadModrinthPlugin("viaversion");
        Path viaBackwards = DOWNLOADER.downloadModrinthPlugin("viabackwards");

        try (PaperServerHandle server = PaperServerHandle.start("26.3", serverJar, List.of(viaVersion, viaBackwards))) {
            server.awaitLog("Done (", Duration.ofSeconds(90));
            assertTrue(server.hasLog("[PE-IT] BOOT_OK"),
                    "Test plugin failed to boot cleanly:\n" + server.tailLogs());

            runClientScenario(server, "1.21.11", "Via12111");
            runClientScenario(server, "26.2", "Via262");
            assertNoServerErrors(server);
        }
    }

    @Test
    @DisplayName("Latest Velocity proxy + PacketEvents proxies 26.3 client cleanly to Paper 26.3 backend")
    public void testLiveVelocityProxyToPaper263() throws Exception {
        Path paperServerJar = DOWNLOADER.downloadPaper("26.3");
        Path velocityServerJar = DOWNLOADER.downloadVelocity(System.getProperty("pe.velocityVersion"));

        try (PaperServerHandle backend = PaperServerHandle.start("26.3", paperServerJar, List.of())) {
            backend.awaitLog("Done (", Duration.ofSeconds(90));
            assertTrue(backend.hasLog("[PE-IT] BOOT_OK"),
                    "Backend Paper failed to boot cleanly:\n" + backend.tailLogs());

            try (VelocityProxyHandle proxy = VelocityProxyHandle.start(velocityServerJar, backend.port())) {
                proxy.awaitLog("Done (", Duration.ofSeconds(60));
                assertTrue(proxy.hasLog("Loaded plugin packetevents"),
                        "PacketEvents did not load on Velocity:\n" + proxy.tailLogs());

                runClientScenario(backend, proxy.port(), "26.3", "VelBot");
                assertNoServerErrors(backend);
                assertNoProxyErrors(proxy);
            }
        }
    }

    private static void runClientScenario(PaperServerHandle server, String clientMcVersion, String username) throws Exception {
        runClientScenario(server, server.port(), clientMcVersion, username);
    }

    private static void runClientScenario(PaperServerHandle server, int connectPort, String clientMcVersion, String username) throws Exception {
        HeadlessMcClient.ProtocolIds ids = HeadlessMcClient.ProtocolIds.forMcVersion(clientMcVersion);
        try (HeadlessMcClient client = new HeadlessMcClient(ids, username)) {
            client.connect("127.0.0.1", connectPort);
            client.awaitPlay(Duration.ofSeconds(20));

            server.awaitLog("[PE-IT] BATTERY_SENT player=" + username, Duration.ofSeconds(20));
            awaitClientPackets(client, Set.of(
                    ids.playBlockUpdateOut(),
                    ids.playAddEntityOut(),
                    ids.playEntityDataOut(),
                    ids.playBossEventOut(),
                    ids.playBundleDelimiterOut()
            ), Duration.ofSeconds(10));

            if (connectPort == server.port()) {
                client.sendPlayKeepAlive(424242L);
                server.awaitLog("[PE-IT] RX_KEEP_ALIVE player=" + username + " id=424242", Duration.ofSeconds(10));
            } else {
                server.awaitLog("[PE-IT] RX_KEEP_ALIVE player=" + username, Duration.ofSeconds(10));
            }

            client.sendPlayUseItem(0, 1, 45.0f, 10.0f);
            server.awaitLog("[PE-IT] RX_USE_ITEM_CANCELLED player=" + username, Duration.ofSeconds(10));

            assertNull(client.disconnectReason(), "Client disconnected unexpectedly: " + client.disconnectReason());
            assertTrue(client.isConnected(), "Client channel closed unexpectedly");
        }
    }

    private static void awaitClientPackets(HeadlessMcClient client, Set<Integer> requiredIds, Duration timeout) throws InterruptedException {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (client.receivedPlayPacketIds().containsAll(requiredIds)) {
                return;
            }
            if (client.disconnectReason() != null) {
                break;
            }
            Thread.sleep(50);
        }
        assertTrue(client.receivedPlayPacketIds().containsAll(requiredIds),
                "Missing expected Play packet IDs. Required=" + requiredIds
                        + ", received=" + client.receivedPlayPacketIds()
                        + ", disconnect=" + client.disconnectReason());
    }

    private static void assertNoServerErrors(PaperServerHandle server) {
        for (String forbidden : List.of("NoClassDefFoundError", "NoSuchFieldError", "DecoderException", "[PE-IT] BATTERY_ERROR")) {
            assertTrue(!server.hasLog(forbidden),
                    "Forbidden error '" + forbidden + "' found in Paper server logs:\n" + server.tailLogs());
        }
    }

    private static void assertNoProxyErrors(VelocityProxyHandle proxy) {
        for (String forbidden : List.of("NoClassDefFoundError", "NoSuchFieldError", "DecoderException", "Can't load plugin packetevents")) {
            assertTrue(!proxy.hasLog(forbidden),
                    "Forbidden error '" + forbidden + "' found in Velocity logs:\n" + proxy.tailLogs());
        }
    }

    private static final class VelocityProxyHandle implements AutoCloseable {
        private final Path workDir;
        private final int port;
        private final Process process;
        private final List<String> logs = new CopyOnWriteArrayList<>();
        private final Thread readerThread;

        private VelocityProxyHandle(Path workDir, int port, Process process) {
            this.workDir = workDir;
            this.port = port;
            this.process = process;
            this.readerThread = Thread.ofVirtual().start(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        logs.add(line);
                    }
                } catch (IOException ignored) {
                }
            });
        }

        static VelocityProxyHandle start(Path velocityServerJar, int backendPort) throws IOException {
            Path workDir = Files.createTempDirectory("pe-it-velocity-");
            Path pluginsDir = workDir.resolve("plugins");
            Files.createDirectories(pluginsDir);

            Files.copy(VELOCITY_JAR, pluginsDir.resolve(VELOCITY_JAR.getFileName()), StandardCopyOption.REPLACE_EXISTING);

            int port = PaperServerHandle.findFreePort();
            Files.writeString(workDir.resolve("forwarding.secret"), "pe-it-secret\n");
            Files.writeString(workDir.resolve("velocity.toml"),
                    "config-version = \"2.7\"\n"
                            + "bind = \"127.0.0.1:" + port + "\"\n"
                            + "motd = \"PE Integration Test\"\n"
                            + "show-max-players = 10\n"
                            + "online-mode = false\n"
                            + "force-key-authentication = false\n"
                            + "player-info-forwarding-mode = \"none\"\n"
                            + "forwarding-secret-file = \"forwarding.secret\"\n"
                            + "[servers]\n"
                            + "backend = \"127.0.0.1:" + backendPort + "\"\n"
                            + "try = [\"backend\"]\n"
                            + "[forced-hosts]\n"
                            + "[advanced]\n"
                            + "compression-threshold = 256\n"
                            + "connection-timeout = 5000\n"
                            + "read-timeout = 30000\n");

            List<String> cmd = new ArrayList<>();
            cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            cmd.add("-Xms256M");
            cmd.add("-Xmx512M");
            cmd.add("-jar");
            cmd.add(velocityServerJar.toAbsolutePath().toString());

            Process proc = new ProcessBuilder(cmd)
                    .directory(workDir.toFile())
                    .redirectErrorStream(true)
                    .start();
            return new VelocityProxyHandle(workDir, port, proc);
        }

        int port() {
            return port;
        }

        boolean hasLog(String needle) {
            return logs.stream().anyMatch(line -> line.contains(needle));
        }

        void awaitLog(String needle, Duration timeout) throws InterruptedException {
            Instant deadline = Instant.now().plus(timeout);
            while (Instant.now().isBefore(deadline)) {
                if (hasLog(needle)) {
                    return;
                }
                if (!process.isAlive()) {
                    throw new IllegalStateException("Velocity exited prematurely with code " + process.exitValue() + ":\n" + tailLogs());
                }
                Thread.sleep(100);
            }
            throw new IllegalStateException("Timed out waiting for '" + needle + "' in Velocity logs:\n" + tailLogs());
        }

        String tailLogs() {
            int start = Math.max(0, logs.size() - 60);
            return String.join("\n", logs.subList(start, logs.size()));
        }

        @Override
        public void close() {
            try {
                if (process.isAlive()) {
                    try (OutputStreamWriter writer = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8)) {
                        writer.write("shutdown\n");
                        writer.flush();
                    } catch (IOException ignored) {
                    }
                    if (!process.waitFor(10, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                        process.waitFor(5, TimeUnit.SECONDS);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            } finally {
                readerThread.interrupt();
                PaperServerHandle.deleteQuietly(workDir);
            }
        }
    }

    private static final class PaperServerHandle implements AutoCloseable {
        private final Path workDir;
        private final int port;
        private final Process process;
        private final List<String> logs = new CopyOnWriteArrayList<>();
        private final Thread readerThread;

        private PaperServerHandle(Path workDir, int port, Process process) {
            this.workDir = workDir;
            this.port = port;
            this.process = process;
            this.readerThread = Thread.ofVirtual().start(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        logs.add(line);
                    }
                } catch (IOException ignored) {
                }
            });
        }

        static PaperServerHandle start(String mcVersion, Path serverJar, List<Path> extraPlugins) throws IOException {
            Path workDir = Files.createTempDirectory("pe-it-paper-" + mcVersion + "-");
            Path pluginsDir = workDir.resolve("plugins");
            Files.createDirectories(pluginsDir);

            Files.copy(PAPER_JAR, pluginsDir.resolve(PAPER_JAR.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            Files.copy(TEST_PLUGIN_JAR, pluginsDir.resolve(TEST_PLUGIN_JAR.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            for (Path extra : extraPlugins) {
                Files.copy(extra, pluginsDir.resolve(extra.getFileName()), StandardCopyOption.REPLACE_EXISTING);
            }

            int port = findFreePort();
            Files.writeString(workDir.resolve("eula.txt"), "eula=true\n");
            Files.writeString(workDir.resolve("server.properties"),
                    "server-port=" + port + "\n"
                            + "online-mode=false\n"
                            + "white-list=false\n"
                            + "enforce-whitelist=false\n"
                            + "level-type=minecraft\\:flat\n"
                            + "spawn-monsters=false\n"
                            + "spawn-animals=false\n"
                            + "spawn-npcs=false\n"
                            + "allow-nether=false\n"
                            + "view-distance=2\n"
                            + "simulation-distance=2\n"
                            + "max-players=10\n"
                            + "pause-when-empty-seconds=-1\n");

            List<String> cmd = new ArrayList<>();
            cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            cmd.add("-Xms512M");
            cmd.add("-Xmx1024M");
            cmd.add("-Dcom.mojang.eula.agree=true");
            cmd.add("-jar");
            cmd.add(serverJar.toAbsolutePath().toString());
            cmd.add("--nogui");

            Process proc = new ProcessBuilder(cmd)
                    .directory(workDir.toFile())
                    .redirectErrorStream(true)
                    .start();
            return new PaperServerHandle(workDir, port, proc);
        }

        int port() {
            return port;
        }

        boolean hasLog(String needle) {
            return logs.stream().anyMatch(line -> line.contains(needle));
        }

        void awaitLog(String needle, Duration timeout) throws InterruptedException {
            Instant deadline = Instant.now().plus(timeout);
            while (Instant.now().isBefore(deadline)) {
                if (hasLog(needle)) {
                    return;
                }
                if (!process.isAlive()) {
                    throw new IllegalStateException("Paper exited prematurely with code " + process.exitValue() + ":\n" + tailLogs());
                }
                Thread.sleep(100);
            }
            throw new IllegalStateException("Timed out waiting for '" + needle + "' in Paper logs:\n" + tailLogs());
        }

        String tailLogs() {
            int start = Math.max(0, logs.size() - 60);
            return String.join("\n", logs.subList(start, logs.size()));
        }

        @Override
        public void close() {
            try {
                if (process.isAlive()) {
                    try (OutputStreamWriter writer = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8)) {
                        writer.write("stop\n");
                        writer.flush();
                    } catch (IOException ignored) {
                    }
                    if (!process.waitFor(15, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                        process.waitFor(5, TimeUnit.SECONDS);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            } finally {
                readerThread.interrupt();
                deleteQuietly(workDir);
            }
        }

        private static int findFreePort() throws IOException {
            try (ServerSocket socket = new ServerSocket(0)) {
                return socket.getLocalPort();
            }
        }

        private static void deleteQuietly(Path dir) {
            try (var walk = Files.walk(dir)) {
                walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
            } catch (IOException ignored) {
            }
        }
    }
}
