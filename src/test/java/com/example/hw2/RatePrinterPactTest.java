package com.example.hw2;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.RequestResponsePact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "currency-rate-provider")
final class RatePrinterPactTest {
    @Pact(consumer = "rate-printer", provider = "currency-rate-provider")
    RequestResponsePact usdRubRate(PactDslWithProvider builder) {
        PactDslJsonBody responseBody = new PactDslJsonBody()
                .stringValue("pair", "USDRUB")
                .decimalType("rate", 92.63)
                .stringMatcher("timestamp", "\\d{4}-\\d{2}-\\d{2}T.*Z", "2026-05-19T17:45:18.303605Z");

        return builder
                .given("USDRUB rate is available")
                .uponReceiving("a request for the current USDRUB rate")
                .method("GET")
                .path("/rates/USDRUB")
                .willRespondWith()
                .status(200)
                .headers(Map.of("Content-Type", "application/json; charset=utf-8"))
                .body(responseBody)
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "usdRubRate")
    void readsUsdRubRateFromProvider(MockServer mockServer) throws Exception {
        CurrencyRateClient client = new CurrencyRateClient();

        BigDecimal rate = client.requestRate(mockServer.getUrl() + "/rates/USDRUB");

        assertEquals(new BigDecimal("92.63"), rate);
    }
}
