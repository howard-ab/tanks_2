package com.example.hw2;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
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

        while (true) {
            try {
                List<ServiceInstance> instances = discovery.snapshot();
                ServiceInstance instance = discovery.pick();
                BigDecimal rate = requestRate(instance.rateUrl());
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

    private static BigDecimal requestRate(String providerUrl) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(providerUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(2000);
        connection.setReadTimeout(2000);

        int statusCode = connection.getResponseCode();
        InputStream stream = statusCode >= 200 && statusCode < 300
                ? connection.getInputStream()
                : connection.getErrorStream();
        String body = readBody(stream);

        if (statusCode != 200) {
            throw new IOException("provider returned HTTP " + statusCode + ": " + body);
        }

        return extractRate(body);
    }

    private static String readBody(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        byte[] bytes = stream.readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static BigDecimal extractRate(String json) throws IOException {
        String marker = "\"rate\":";
        int start = json.indexOf(marker);
        if (start < 0) {
            throw new IOException("rate field is missing in response: " + json);
        }

        start += marker.length();
        int end = start;
        while (end < json.length()) {
            char ch = json.charAt(end);
            if ((ch >= '0' && ch <= '9') || ch == '.' || ch == '-') {
                end++;
            } else {
                break;
            }
        }

        if (end == start) {
            throw new IOException("rate field is empty in response: " + json);
        }
        return new BigDecimal(json.substring(start, end));
    }
}
