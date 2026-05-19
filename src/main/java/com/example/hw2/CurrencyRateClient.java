package com.example.hw2;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class CurrencyRateClient {
    private static final Logger log = LoggerFactory.getLogger(CurrencyRateClient.class);

    private final String clientName;
    private final MeterRegistry meterRegistry;

    public CurrencyRateClient() {
        this("rate-printer", null);
    }

    public CurrencyRateClient(String clientName, MeterRegistry meterRegistry) {
        this.clientName = clientName;
        this.meterRegistry = meterRegistry;
    }

    public BigDecimal requestRate(String providerUrl) throws IOException {
        long started = System.nanoTime();
        int statusCode = 0;
        log.info("{} sending request method=GET url={}", clientName, providerUrl);
        HttpURLConnection connection = (HttpURLConnection) new URL(providerUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("X-Client-Name", clientName);
        connection.setConnectTimeout(2000);
        connection.setReadTimeout(2000);

        try {
            statusCode = connection.getResponseCode();
            InputStream stream = statusCode >= 200 && statusCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            String body = readBody(stream);

            if (statusCode != 200) {
                log.info("{} received response status={} url={}", clientName, statusCode, providerUrl);
                throw new IOException("provider returned HTTP " + statusCode + ": " + body);
            }

            BigDecimal rate = extractRate(body);
            log.info("{} received response status={} url={} rate={}", clientName, statusCode, providerUrl, rate);
            return rate;
        } finally {
            recordClientMetrics(providerUrl, statusCode, started);
        }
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

    private void recordClientMetrics(String providerUrl, int statusCode, long started) {
        if (meterRegistry == null) {
            return;
        }
        Iterable<Tag> tags = Tags.client(clientName, providerUrl, statusCode);
        meterRegistry.counter("currency_client_requests_total", tags).increment();
        Timer.builder("currency_client_request_duration")
                .description("Rate printer HTTP request time")
                .tags(tags)
                .publishPercentiles(0.5, 0.95, 0.99)
                .publishPercentileHistogram()
                .register(meterRegistry)
                .record(Duration.ofNanos(System.nanoTime() - started));
    }
}
