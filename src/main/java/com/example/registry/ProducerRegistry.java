package com.example.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.curator.framework.CuratorFramework;
import org.apache.zookeeper.CreateMode;

import java.io.Closeable;
import java.nio.charset.StandardCharsets;

public final class ProducerRegistry implements Closeable {
    private final CuratorFramework client;
    private final String basePath;
    private final ObjectMapper mapper;
    private volatile String registeredPath;

    public ProducerRegistry(CuratorFramework client, String basePath) {
        this.client = client;
        this.basePath = normalizeBasePath(basePath);
        this.mapper = new ObjectMapper();
    }

    public void start(ServiceInstance instance) {
        try {
            String servicePath = basePath + "/" + instance.serviceName() + "/instances";
            client.create().creatingParentsIfNeeded().withMode(CreateMode.PERSISTENT).forPath(servicePath);
        } catch (Exception ignored) {
        }

        try {
            String nodePath = basePath + "/" + instance.serviceName() + "/instances/" + instance.id();
            byte[] payload = mapper.writeValueAsBytes(instance);
            if (client.checkExists().forPath(nodePath) != null) {
                client.delete().forPath(nodePath);
            }
            registeredPath = client.create()
                    .withMode(CreateMode.EPHEMERAL)
                    .forPath(nodePath, payload);
        } catch (Exception e) {
            throw new RuntimeException("Failed to register producer", e);
        }
    }

    @Override
    public void close() {
        try {
            if (registeredPath != null && client.checkExists().forPath(registeredPath) != null) {
                client.delete().forPath(registeredPath);
            }
        } catch (Exception ignored) {
        }
    }

    private static String normalizeBasePath(String p) {
        if (p == null || p.isBlank()) return "/services";
        return p.startsWith("/") ? p : "/" + p;
    }
}
