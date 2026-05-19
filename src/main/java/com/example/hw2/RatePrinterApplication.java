package com.example.hw2;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ConfigurableApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class RatePrinterApplication {
    private static final Logger log = LoggerFactory.getLogger(RatePrinterApplication.class);
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RatePrinterApplication() {
    }

    public static void main(String[] args) throws Exception {
        String zkConnectString = args.length > 0 ? args[0] : "localhost:2181";
        String basePath = args.length > 1 ? args[1] : "/services";
        int actuatorPort = args.length > 2 ? Integer.parseInt(args[2]) : 18082;
        String serviceLabel = args.length > 3 ? args[3] : "client";

        ConfigurableApplicationContext actuator = ObservabilityApplication.start(serviceLabel, actuatorPort);
        MeterRegistry meterRegistry = actuator.getBean(MeterRegistry.class);

        var zkClient = ZkClientFactory.create(zkConnectString);
        ConsumerDiscovery discovery = new ConsumerDiscovery(zkClient, basePath, SERVICE_NAME);
        discovery.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            discovery.close();
            zkClient.close();
            actuator.close();
        }));

        log.info("Starting {} version {}", serviceLabel, VersionInfo.version());
        log.info("{} started. ZooKeeper={}, metrics=http://localhost:{}/actuator/prometheus",
                serviceLabel,
                zkConnectString,
                actuatorPort);
        System.out.println("rate-printer started. ZooKeeper: " + zkConnectString
                + ", metrics http://localhost:" + actuatorPort + "/actuator/prometheus");
        CurrencyRateClient rateClient = new CurrencyRateClient(serviceLabel, meterRegistry);

        while (true) {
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

            Thread.sleep(5000);
        }
    }
}
