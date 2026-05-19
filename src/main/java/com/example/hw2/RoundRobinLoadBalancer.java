package com.example.hw2;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class RoundRobinLoadBalancer {
    private final List<ServiceInstance> instances;
    private final AtomicInteger index;

    public RoundRobinLoadBalancer(List<ServiceInstance> instances) {
        this.instances = instances;
        this.index = new AtomicInteger(0);
    }

    public ServiceInstance pick() {
        int size = instances.size();
        if (size == 0) {
            throw new IllegalStateException("No provider instances registered in ZooKeeper");
        }
        int selected = Math.floorMod(index.getAndIncrement(), size);
        return instances.get(selected);
    }
}
