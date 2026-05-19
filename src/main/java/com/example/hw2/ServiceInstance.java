package com.example.hw2;

public final class ServiceInstance {
    private String id;
    private String serviceName;
    private String host;
    private int port;

    public ServiceInstance() {
    }

    public ServiceInstance(String id, String serviceName, String host, int port) {
        this.id = id;
        this.serviceName = serviceName;
        this.host = host;
        this.port = port;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String rateUrl() {
        return "http://" + host + ":" + port + "/rates/USDRUB";
    }
}
