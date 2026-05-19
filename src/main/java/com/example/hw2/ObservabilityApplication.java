package com.example.hw2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableAutoConfiguration
public class ObservabilityApplication {
    public static ConfigurableApplicationContext start(String serviceName, int port) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.application.name", serviceName);
        properties.put("server.port", port);
        properties.put("management.endpoints.web.exposure.include", "health,info,metrics,prometheus");
        properties.put("management.endpoint.health.show-details", "always");
        properties.put("management.metrics.tags.application", serviceName);
        properties.put("management.metrics.distribution.percentiles-histogram.http.server.requests", "true");
        properties.put("management.metrics.distribution.percentiles.currency_provider_request_duration", "0.5,0.95,0.99");
        properties.put("management.metrics.distribution.percentiles.currency_client_request_duration", "0.5,0.95,0.99");
        properties.put("info.app.name", serviceName);
        properties.put("info.app.version", VersionInfo.version());
        properties.put("logging.pattern.console", "%d{yyyy-MM-dd HH:mm:ss.SSS} %-5level [%logger{36}] %msg%n");

        SpringApplication application = new SpringApplicationBuilder(ObservabilityApplication.class)
                .web(WebApplicationType.SERVLET)
                .properties(properties)
                .applicationStartup(new BufferingApplicationStartup(2048))
                .build();
        application.setRegisterShutdownHook(false);
        return application.run();
    }
}
