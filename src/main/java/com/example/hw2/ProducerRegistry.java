package com.example.hw2;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.curator.framework.CuratorFramework;
import org.apache.zookeeper.KeeperException;
import org.apache.zookeeper.CreateMode;

import java.io.Closeable;

public final class ProducerRegistry implements Closeable {
    private final CuratorFramework client;
    private final String basePath;
    private final ObjectMapper mapper;
    private String registeredPath;

    public ProducerRegistry(CuratorFramework client, String basePath) {
        this.client = client;
        this.basePath = normalizeBasePath(basePath);
        this.mapper = new ObjectMapper();
    }

    public void register(ServiceInstance instance) {
        String servicePath = basePath + "/" + instance.getServiceName() + "/instances";
        String nodePath = servicePath + "/" + instance.getId();

        try {
            ensureServicePath(servicePath);
            byte[] payload = mapper.writeValueAsBytes(instance);
            registeredPath = client.create()
                    .withMode(CreateMode.EPHEMERAL)
                    .forPath(nodePath, payload);
        } catch (Exception e) {
            throw new RuntimeException("Failed to register producer in ZooKeeper", e);
        }
    }

    private void ensureServicePath(String servicePath) throws Exception {
        try {
            client.create().creatingParentsIfNeeded().withMode(CreateMode.PERSISTENT).forPath(servicePath);
        } catch (KeeperException.NodeExistsException ignored) {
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

    private static String normalizeBasePath(String path) {
        if (path == null || path.isBlank()) {
            return "/services";
        }
        return path.startsWith("/") ? path : "/" + path;
    }
}
