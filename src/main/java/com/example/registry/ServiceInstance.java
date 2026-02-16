package com.example.registry;

import java.util.Map;

public record ServiceInstance(
        String id,
        String serviceName,
        String host,
        int port,
        Map<String, String> metadata
) {}
