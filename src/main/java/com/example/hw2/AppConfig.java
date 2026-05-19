package com.example.hw2;

public final class AppConfig {
    private final int httpPort;
    private final String zkConnectString;
    private final String host;
    private final String zkBasePath;
    private final String serviceLabel;
    private final int managementPort;
    private final int pollIntervalSeconds;
    private final int shutdownTimeoutSeconds;

    private AppConfig(
            int httpPort,
            String zkConnectString,
            String host,
            String zkBasePath,
            String serviceLabel,
            int managementPort,
            int pollIntervalSeconds,
            int shutdownTimeoutSeconds
    ) {
        this.httpPort = httpPort;
        this.zkConnectString = zkConnectString;
        this.host = host;
        this.zkBasePath = zkBasePath;
        this.serviceLabel = serviceLabel;
        this.managementPort = managementPort;
        this.pollIntervalSeconds = pollIntervalSeconds;
        this.shutdownTimeoutSeconds = shutdownTimeoutSeconds;
    }

    public static AppConfig provider(String[] args) {
        int httpPort = intValue("HTTP_PORT", arg(args, 0, "8080"));
        return new AppConfig(
                httpPort,
                value("ZK_CONNECT_STRING", arg(args, 1, "localhost:2181")),
                value("SERVICE_HOST", arg(args, 2, "localhost")),
                value("ZK_BASE_PATH", arg(args, 3, "/services")),
                value("SERVICE_LABEL", arg(args, 4, "service1")),
                intValue("MANAGEMENT_PORT", arg(args, 5, Integer.toString(httpPort + 10000))),
                intValue("POLL_INTERVAL_SECONDS", "5"),
                intValue("SHUTDOWN_TIMEOUT_SECONDS", "10")
        );
    }

    public static AppConfig client(String[] args) {
        return new AppConfig(
                intValue("HTTP_PORT", "0"),
                value("ZK_CONNECT_STRING", arg(args, 0, "localhost:2181")),
                value("SERVICE_HOST", "localhost"),
                value("ZK_BASE_PATH", arg(args, 1, "/services")),
                value("SERVICE_LABEL", arg(args, 3, "client")),
                intValue("MANAGEMENT_PORT", arg(args, 2, "18082")),
                intValue("POLL_INTERVAL_SECONDS", "5"),
                intValue("SHUTDOWN_TIMEOUT_SECONDS", "10")
        );
    }

    public int httpPort() {
        return httpPort;
    }

    public String zkConnectString() {
        return zkConnectString;
    }

    public String host() {
        return host;
    }

    public String zkBasePath() {
        return zkBasePath;
    }

    public String serviceLabel() {
        return serviceLabel;
    }

    public int managementPort() {
        return managementPort;
    }

    public int pollIntervalSeconds() {
        return pollIntervalSeconds;
    }

    public int shutdownTimeoutSeconds() {
        return shutdownTimeoutSeconds;
    }

    private static String value(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int intValue(String name, String fallback) {
        return Integer.parseInt(value(name, fallback));
    }

    private static String arg(String[] args, int index, String fallback) {
        return args.length > index ? args[index] : fallback;
    }
}
