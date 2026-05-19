package com.example.hw2;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ConfigurableApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RatePrinterApplication {
    private static final Logger log = LoggerFactory.getLogger(RatePrinterApplication.class);
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RatePrinterApplication() {
    }

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.client(args);
        AtomicBoolean running = new AtomicBoolean(true);

        ConfigurableApplicationContext actuator = ObservabilityApplication.start(config.serviceLabel(), config.managementPort());
        MeterRegistry meterRegistry = actuator.getBean(MeterRegistry.class);

        var zkClient = ZkClientFactory.create(config.zkConnectString());
        ConsumerDiscovery discovery = new ConsumerDiscovery(zkClient, config.zkBasePath(), SERVICE_NAME);
        discovery.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutdown requested. Stop polling and wait up to {} seconds", config.shutdownTimeoutSeconds());
            running.set(false);
            try {
                TimeUnit.SECONDS.sleep(Math.min(1, config.shutdownTimeoutSeconds()));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                discovery.close();
                zkClient.close();
                actuator.close();
                log.info("Shutdown completed");
            }
        }));

        log.info("Starting {} version {}", config.serviceLabel(), VersionInfo.version());
        log.info("{} started. ZooKeeper={}, metrics=http://localhost:{}/actuator/prometheus",
                config.serviceLabel(),
                config.zkConnectString(),
                config.managementPort());
        System.out.println("rate-printer started. ZooKeeper: " + config.zkConnectString()
                + ", metrics http://localhost:" + config.managementPort() + "/actuator/prometheus");
        CurrencyRateClient rateClient = new CurrencyRateClient(config.serviceLabel(), meterRegistry);

        while (running.get()) {
            try {
                List<ServiceInstance> instances = discovery.snapshot();
                ServiceInstance instance = discovery.pick();
                BigDecimal rate = rateClient.requestRate(instance.rateUrl());
                System.out.printf("%s instances=%d selected=%s:%d USDRUB rate: %s%n",
                        LocalDateTime.now().format(TIME_FORMAT),
                        instances.size(),
                        instance.getHost(),
                        instance.getPort(),
                        rate);
            } catch (Exception e) {
                System.out.println(LocalDateTime.now().format(TIME_FORMAT)
                        + " failed to request USDRUB rate: "
                        + e.getMessage());
            }

            TimeUnit.SECONDS.sleep(config.pollIntervalSeconds());
        }
    }
}
