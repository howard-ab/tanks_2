package com.example.registry;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class RoundRobinLoadBalancer {
    private final List<ServiceInstance> instances;
    private final AtomicInteger idx;

    public RoundRobinLoadBalancer(List<ServiceInstance> instances) {
        this.instances = instances;
        this.idx = new AtomicInteger(0);
    }

    public ServiceInstance pick() {
        int size = instances.size();
        if (size == 0) throw new IllegalStateException("No instances available");
        int i = Math.floorMod(idx.getAndIncrement(), size);
        return instances.get(i);
    }
}
