package com.example.hw2;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.time.Instant;

@Provider("currency-rate-provider")
@PactBroker(url = "http://localhost:9292")
@EnabledIfSystemProperty(named = "pact.provider.verification", matches = "true")
final class CurrencyRateProviderPactVerificationTest {
    private static final int PORT = 18080;
    private static HttpServer server;

    @BeforeAll
    static void startProvider() throws Exception {
        server = CurrencyRateProviderApplication.createServer(PORT, new CurrencyRateService() {
            @Override
            public BigDecimal currentUsdRubRate() {
                return new BigDecimal("92.63");
            }

            @Override
            public Instant timestamp() {
                return Instant.parse("2026-05-19T17:45:18.303605Z");
            }
        });
        server.start();
    }

    @AfterAll
    static void stopProvider() {
        if (server != null) {
            server.stop(0);
        }
    }

    @BeforeEach
    void before(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", PORT, "/"));
    }

    @State("USDRUB rate is available")
    void usdRubRateIsAvailable() {
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPact(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
