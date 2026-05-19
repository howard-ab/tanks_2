package com.example.hw2;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;

public final class ZkClientFactory {
    private ZkClientFactory() {
    }

    public static CuratorFramework create(String connectString) {
        CuratorFramework client = CuratorFrameworkFactory.newClient(
                connectString,
                new ExponentialBackoffRetry(500, 10)
        );
        client.start();
        return client;
    }
}
