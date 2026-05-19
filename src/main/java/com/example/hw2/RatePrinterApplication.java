package com.example.hw2;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class RatePrinterApplication {
    private static final String SERVICE_NAME = "currency-rate-provider";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RatePrinterApplication() {
    }

    public static void main(String[] args) throws Exception {
        String zkConnectString = args.length > 0 ? args[0] : "localhost:2181";
        String basePath = args.length > 1 ? args[1] : "/services";

        var zkClient = ZkClientFactory.create(zkConnectString);
        ConsumerDiscovery discovery = new ConsumerDiscovery(zkClient, basePath, SERVICE_NAME);
        discovery.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            discovery.close();
            zkClient.close();
        }));

        System.out.println("rate-printer started. ZooKeeper: " + zkConnectString);
        CurrencyRateClient rateClient = new CurrencyRateClient();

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
