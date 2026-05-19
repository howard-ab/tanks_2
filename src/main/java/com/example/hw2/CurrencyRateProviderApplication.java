package com.example.hw2;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class CurrencyRateProviderApplication {
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final String PAIR = "USDRUB";
    private static final BigDecimal BASE_RATE = new BigDecimal("92.50");

    private CurrencyRateProviderApplication() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        String zkConnectString = args.length > 1 ? args[1] : "localhost:2181";
        String host = args.length > 2 ? args[2] : "localhost";
        String basePath = args.length > 3 ? args[3] : "/services";

        var zkClient = ZkClientFactory.create(zkConnectString);
        ServiceInstance instance = new ServiceInstance(
                UUID.randomUUID().toString(),
                SERVICE_NAME,
                host,
                port
        );
        ProducerRegistry registry = new ProducerRegistry(zkClient, basePath);
        registry.register(instance);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        CurrencyRateService rateService = new CurrencyRateService();
        server.createContext("/rates/USDRUB", exchange -> handleRateRequest(exchange, rateService));
        server.createContext("/health", CurrencyRateProviderApplication::handleHealthRequest);
        server.setExecutor(null);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            registry.close();
            zkClient.close();
        }));

        server.start();
        System.out.printf(Locale.US,
                "currency-rate-provider registered in ZooKeeper and started on http://%s:%d/rates/%s%n",
                host,
                port,
                PAIR);
    }

    private static void handleRateRequest(HttpExchange exchange, CurrencyRateService rateService) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }

        BigDecimal rate = rateService.currentUsdRubRate();
        String response = "{"
                + "\"pair\":\"" + PAIR + "\","
                + "\"rate\":" + rate + ","
                + "\"timestamp\":\"" + Instant.now() + "\""
                + "}";
        send(exchange, 200, response);
    }

    private static void handleHealthRequest(HttpExchange exchange) throws IOException {
        send(exchange, 200, "{\"status\":\"UP\"}");
    }

    private static void send(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static final class CurrencyRateService {
        BigDecimal currentUsdRubRate() {
            double randomDelta = ThreadLocalRandom.current().nextDouble(-1.25, 1.25);
            return BASE_RATE.add(BigDecimal.valueOf(randomDelta)).setScale(2, RoundingMode.HALF_UP);
        }
    }
}
