package com.starlightstays.room.dto;

public class InstanceInfoResponse {
    private String instanceId;
    private String host;
    private int port;
    private String serviceName;

    public InstanceInfoResponse() {}

    public InstanceInfoResponse(String instanceId, String host, int port, String serviceName) {
        this.instanceId = instanceId;
        this.host = host;
        this.port = port;
        this.serviceName = serviceName;
    }

    public String getInstanceId() { return instanceId; }
    public void setInstanceId(String instanceId) { this.instanceId = instanceId; }
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
}
