package com.example.hw2;

public final class VersionInfo {
    private VersionInfo() {
    }

    public static String version() {
        String implementationVersion = VersionInfo.class.getPackage().getImplementationVersion();
        return implementationVersion == null || implementationVersion.isBlank() ? "1.0.0" : implementationVersion;
    }
}
