package com.ai.workbox.model;

public class ApiConfig {

    private String apiUrl;
    private String apiKey;
    private String apiModel;

    public ApiConfig() {
        this.apiUrl = "";
        this.apiKey = "";
        this.apiModel = "";
    }

    public ApiConfig(String apiUrl, String apiKey, String apiModel) {
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.apiModel = apiModel;
    }

    public String getApiUrl() {
        return apiUrl != null ? apiUrl : "";
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getApiKey() {
        return apiKey != null ? apiKey : "";
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiModel() {
        return apiModel != null ? apiModel : "";
    }

    public void setApiModel(String apiModel) {
        this.apiModel = apiModel;
    }

    public boolean isComplete() {
        return !getApiUrl().isEmpty() && !getApiKey().isEmpty() && !getApiModel().isEmpty();
    }
}
