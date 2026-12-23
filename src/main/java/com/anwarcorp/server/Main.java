package com.anwarcorp.server;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Production entry point for the ANWAR CORPORATION Java HTTP web server.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        String host = resolveSetting(args, 0, "BIND_HOST", "0.0.0.0");
        int port = parsePort(resolveSetting(args, 1, "PORT", "8080"));
        Path webRoot = Path.of(resolveSetting(args, 2, "WEB_ROOT", "public"));
        Path dataDir = Path.of(resolveSetting(args, 3, "DATA_DIR", "data"));
        Path resRoot = Path.of(resolveSetting(args, 4, "RES_DIR", "res"));

        RunningServer server = startServer(host, port, webRoot, dataDir, resRoot);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(2)));

        System.out.printf(
                "ANWAR CORPORATION server listening on http://%s:%d (webRoot=%s, resRoot=%s)%n",
                host,
                server.port(),
                webRoot.toAbsolutePath().normalize(),
                resRoot.toAbsolutePath().normalize()
        );
    }

    public static RunningServer startServer(String host, int port, Path webRoot, Path dataDir)
            throws IOException {
        Path normalized = webRoot.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        Path resRoot = (parent != null ? parent : normalized).resolve("res").normalize();
        return startServer(host, port, webRoot, dataDir, resRoot);
    }

    public static RunningServer startServer(String host, int port, Path webRoot, Path dataDir, Path resRoot)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 128);
        InquiryStore inquiryStore = new InquiryStore(dataDir);

        server.createContext("/api/", new ApiHandler(inquiryStore));
        server.createContext("/", new StaticFileHandler(webRoot, resRoot));

        ExecutorService executor = Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors() * 2)
        );
        server.setExecutor(executor);
        server.start();

        int actualPort = server.getAddress().getPort();
        return new RunningServer(server, executor, actualPort);
    }

    private static String resolveSetting(String[] args, int index, String envName, String fallback) {
        if (args != null && index < args.length && args[index] != null && !args[index].isBlank()) {
            return args[index].trim();
        }
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return fallback;
    }

    private static int parsePort(String raw) {
        try {
            int port = Integer.parseInt(raw);
            if (port < 0 || port > 65535) {
                throw new IllegalArgumentException("Port out of range: " + port);
            }
            return port;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid PORT value: " + raw, ex);
        }
    }

    /**
     * Handle for managing a live server instance and its worker pool.
     */
    public static final class RunningServer implements AutoCloseable {
        private final HttpServer httpServer;
        private final ExecutorService executor;
        private final int port;

        RunningServer(HttpServer httpServer, ExecutorService executor, int port) {
            this.httpServer = httpServer;
            this.executor = executor;
            this.port = port;
        }

        public int port() {
            return port;
        }

        public void stop(int delaySeconds) {
            httpServer.stop(delaySeconds);
            executor.shutdown();
        }

        @Override
        public void close() {
            stop(0);
        }
    }
}

