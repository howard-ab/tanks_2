package com.example.hw2;

import io.micrometer.core.instrument.Tag;

import java.util.List;

final class Tags {
    private Tags() {
    }

    static Iterable<Tag> provider(String service, String client, int status) {
        return List.of(
                Tag.of("service", service),
                Tag.of("client", client),
                Tag.of("status", Integer.toString(status))
        );
    }

    static Iterable<Tag> client(String client, String providerUrl, int status) {
        return List.of(
                Tag.of("client", client),
                Tag.of("provider", providerUrl),
                Tag.of("status", Integer.toString(status))
        );
    }
}
