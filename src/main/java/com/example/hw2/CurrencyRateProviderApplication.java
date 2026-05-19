package com.example.hw2;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

public final class CurrencyRateProviderApplication {
    private static final Logger log = LoggerFactory.getLogger(CurrencyRateProviderApplication.class);
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final String PAIR = "USDRUB";

    private CurrencyRateProviderApplication() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        String zkConnectString = args.length > 1 ? args[1] : "localhost:2181";
        String host = args.length > 2 ? args[2] : "localhost";
        String basePath = args.length > 3 ? args[3] : "/services";
        String serviceLabel = args.length > 4 ? args[4] : "service1";
        int actuatorPort = args.length > 5 ? Integer.parseInt(args[5]) : port + 10000;

        ConfigurableApplicationContext actuator = ObservabilityApplication.start(serviceLabel, actuatorPort);
        MeterRegistry meterRegistry = actuator.getBean(MeterRegistry.class);

        var zkClient = ZkClientFactory.create(zkConnectString);
        ServiceInstance instance = new ServiceInstance(
                UUID.randomUUID().toString(),
                SERVICE_NAME,
                host,
                port
        );
        ProducerRegistry registry = new ProducerRegistry(zkClient, basePath);
        registry.register(instance);

        HttpServer server = createServer(port, new RandomCurrencyRateService(), meterRegistry, serviceLabel);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            registry.close();
            zkClient.close();
            actuator.close();
        }));

        server.start();
        log.info("Starting {} version {}", serviceLabel, VersionInfo.version());
        log.info("{} registered in ZooKeeper at {} and exposes actuator metrics on http://localhost:{}/actuator/prometheus",
                serviceLabel,
                instance.rateUrl(),
                actuatorPort);
        System.out.printf(Locale.US,
                "%s registered in ZooKeeper and started on http://%s:%d/rates/%s, metrics http://localhost:%d/actuator/prometheus%n",
                serviceLabel,
                host,
                port,
                PAIR,
                actuatorPort);
    }

    static HttpServer createServer(int port, CurrencyRateService rateService) throws IOException {
        return createServer(port, rateService, null, "currency-rate-provider");
    }

    static HttpServer createServer(
            int port,
            CurrencyRateService rateService,
            MeterRegistry meterRegistry,
            String serviceLabel
    ) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/rates/USDRUB", exchange -> handleRateRequest(exchange, rateService, meterRegistry, serviceLabel));
        server.createContext("/health", CurrencyRateProviderApplication::handleHealthRequest);
        server.setExecutor(null);
        return server;
    }

    private static void handleRateRequest(
            HttpExchange exchange,
            CurrencyRateService rateService,
            MeterRegistry meterRegistry,
            String serviceLabel
    ) throws IOException {
        long started = System.nanoTime();
        String client = exchange.getRequestHeaders().getFirst("X-Client-Name");
        if (client == null || client.isBlank()) {
            client = "unknown";
        }
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        log.info("{} received request method={} path={} client={}", serviceLabel, method, path, client);

        int status = 200;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            status = 405;
            HttpResponses.sendJson(exchange, 405, "{\"error\":\"method_not_allowed\"}");
            recordProviderMetrics(meterRegistry, serviceLabel, client, status, started);
            log.info("{} sent response status={} client={}", serviceLabel, status, client);
            return;
        }

        try {
            BigDecimal rate = rateService.currentUsdRubRate();
            String response = "{"
                    + "\"pair\":\"" + PAIR + "\","
                    + "\"rate\":" + rate + ","
                    + "\"timestamp\":\"" + rateService.timestamp() + "\""
                    + "}";
            HttpResponses.sendJson(exchange, status, response);
            log.info("{} sent response status={} client={} rate={}", serviceLabel, status, client, rate);
        } catch (Exception e) {
            status = 500;
            HttpResponses.sendJson(exchange, status, "{\"error\":\"internal_error\"}");
            log.error("{} sent response status={} client={} error={}", serviceLabel, status, client, e.getMessage(), e);
        } finally {
            recordProviderMetrics(meterRegistry, serviceLabel, client, status, started);
        }
    }

    private static void handleHealthRequest(HttpExchange exchange) throws IOException {
        HttpResponses.sendJson(exchange, 200, "{\"status\":\"UP\"}");
    }

    private static void recordProviderMetrics(
            MeterRegistry meterRegistry,
            String serviceLabel,
            String client,
            int status,
            long started
    ) {
        if (meterRegistry == null) {
            return;
        }
        Iterable<Tag> tags = Tags.provider(serviceLabel, client, status);
        meterRegistry.counter("currency_provider_requests_total", tags).increment();
        if (status >= 500) {
            meterRegistry.counter("currency_provider_500_errors_total", tags).increment();
        }
        Timer.builder("currency_provider_request_duration")
                .description("Currency provider request processing time")
                .tags(tags)
                .publishPercentiles(0.5, 0.95, 0.99)
                .publishPercentileHistogram()
                .register(meterRegistry)
                .record(Duration.ofNanos(System.nanoTime() - started));
    }
}
