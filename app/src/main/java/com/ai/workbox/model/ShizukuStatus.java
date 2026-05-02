package com.ai.workbox.model;

public class ShizukuStatus {

    private boolean isRunning;
    private String version;
    private boolean hasPermission;

    public ShizukuStatus() {
        this.isRunning = false;
        this.version = "未知";
        this.hasPermission = false;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void setRunning(boolean running) {
        isRunning = running;
    }

    public String getVersion() {
        return version != null ? version : "未知";
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public boolean isHasPermission() {
        return hasPermission;
    }

    public void setHasPermission(boolean hasPermission) {
        this.hasPermission = hasPermission;
    }
}
