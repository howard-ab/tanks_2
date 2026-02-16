package com.example.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.cache.PathChildrenCache;

import java.io.Closeable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ConsumerDiscovery implements Closeable {
    private final CuratorFramework client;
    private final String basePath;
    private final String serviceName;
    private final ObjectMapper mapper;
    private final CopyOnWriteArrayList<ServiceInstance> instances;
    private final RoundRobinLoadBalancer lb;
    private PathChildrenCache cache;

    public ConsumerDiscovery(CuratorFramework client, String basePath, String serviceName) {
        this.client = client;
        this.basePath = normalizeBasePath(basePath);
        this.serviceName = serviceName;
        this.mapper = new ObjectMapper();
        this.instances = new CopyOnWriteArrayList<>();
        this.lb = new RoundRobinLoadBalancer(instances);
    }

    public void start() {
        String path = basePath + "/" + serviceName + "/instances";
        cache = new PathChildrenCache(client, path, true);
        cache.getListenable().addListener((c, event) -> refreshFromCache());
        try {
            cache.start(PathChildrenCache.StartMode.BUILD_INITIAL_CACHE);
            refreshFromCache();
        } catch (Exception e) {
            throw new RuntimeException("Failed to start discovery", e);
        }
    }

    public ServiceInstance pick() {
        return lb.pick();
    }

    public List<ServiceInstance> snapshot() {
        return new ArrayList<>(instances);
    }

    private void refreshFromCache() {
        try {
            List<ServiceInstance> next = new ArrayList<>();
            for (var cd : cache.getCurrentData()) {
                if (cd.getData() == null) continue;
                ServiceInstance si = mapper.readValue(cd.getData(), ServiceInstance.class);
                next.add(si);
            }
            instances.clear();
            instances.addAll(next);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void close() {
        try {
            if (cache != null) cache.close();
        } catch (Exception ignored) {
        }
    }

    private static String normalizeBasePath(String p) {
        if (p == null || p.isBlank()) return "/services";
        return p.startsWith("/") ? p : "/" + p;
    }
}
