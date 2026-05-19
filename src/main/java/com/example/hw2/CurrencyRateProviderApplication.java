package com.example.hw2;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.util.Locale;
import java.util.UUID;

public final class CurrencyRateProviderApplication {
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final String PAIR = "USDRUB";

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

        HttpServer server = createServer(port, new RandomCurrencyRateService());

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

    static HttpServer createServer(int port, CurrencyRateService rateService) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/rates/USDRUB", exchange -> handleRateRequest(exchange, rateService));
        server.createContext("/health", CurrencyRateProviderApplication::handleHealthRequest);
        server.setExecutor(null);
        return server;
    }

    private static void handleRateRequest(HttpExchange exchange, CurrencyRateService rateService) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            HttpResponses.sendJson(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            return;
        }

        BigDecimal rate = rateService.currentUsdRubRate();
        String response = "{"
                + "\"pair\":\"" + PAIR + "\","
                + "\"rate\":" + rate + ","
                + "\"timestamp\":\"" + rateService.timestamp() + "\""
                + "}";
        HttpResponses.sendJson(exchange, 200, response);
    }

    private static void handleHealthRequest(HttpExchange exchange) throws IOException {
        HttpResponses.sendJson(exchange, 200, "{\"status\":\"UP\"}");
    }
}
