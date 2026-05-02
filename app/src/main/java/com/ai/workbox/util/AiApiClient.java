package com.ai.workbox.util;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AiApiClient {

    private static final String TAG = "AiApiClient";
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final Gson gson;
    private final PreferenceManager prefs;

    public AiApiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();
        this.prefs = new PreferenceManager(App.getInstance());
    }

    public String analyzeCode(String codeSnippet, String instruction) {
        if (!prefs.isApiConfigured()) {
            return "错误: AI API未配置，请在设置中填写API信息";
        }

        String apiUrl = prefs.getApiUrl();
        String apiKey = prefs.getApiKey();
        String model = prefs.getApiModel();

        try {
            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", model);

            JsonArray messages = new JsonArray();

            JsonObject systemMsg = new JsonObject();
            systemMsg.addProperty("role", "system");
            systemMsg.addProperty("content", "你是一个Android逆向工程专家。请分析以下代码并提供修改建议。回复请使用中文，格式使用Markdown。");
            messages.add(systemMsg);

            JsonObject userMsg = new JsonObject();
            userMsg.addProperty("role", "user");
            userMsg.addProperty("content", instruction + "\n\n```\n" + codeSnippet + "\n```");
            messages.add(userMsg);

            requestBody.add("messages", messages);
            requestBody.addProperty("temperature", 0.3);
            requestBody.addProperty("max_tokens", 4096);

            String url = apiUrl;
            if (!url.endsWith("/chat/completions")) {
                if (url.endsWith("/")) {
                    url = url + "chat/completions";
                } else if (url.endsWith("/v1")) {
                    url = url + "/chat/completions";
                } else {
                    url = url + "/v1/chat/completions";
                }
            }

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(requestBody.toString(), JSON_TYPE))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String responseBody = response.body().string();
                    JsonObject jsonResponse = gson.fromJson(responseBody, JsonObject.class);
                    if (jsonResponse.has("choices")) {
                        JsonArray choices = jsonResponse.getAsJsonArray("choices");
                        if (choices.size() > 0) {
                            JsonObject firstChoice = choices.get(0).getAsJsonObject();
                            JsonObject message = firstChoice.getAsJsonObject("message");
                            if (message != null && message.has("content")) {
                                return message.get("content").getAsString();
                            }
                        }
                    }
                    return "AI返回格式异常: " + responseBody;
                } else {
                    String errorBody = response.body() != null ? response.body().string() : "无响应体";
                    return "AI请求失败 (HTTP " + response.code() + "): " + errorBody;
                }
            }

        } catch (IOException e) {
            Log.e(TAG, "AI API request failed", e);
            return "AI请求异常: " + e.getMessage();
        }
    }

    public boolean testConnection() {
        if (!prefs.isApiConfigured()) {
            return false;
        }

        try {
            String result = analyzeCode("test", "请回复'连接成功'");
            return result != null && !result.startsWith("错误") && !result.startsWith("AI请求失败") && !result.startsWith("AI请求异常");
        } catch (Exception e) {
            return false;
        }
    }
}
