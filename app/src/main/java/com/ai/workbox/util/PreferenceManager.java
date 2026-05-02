package com.ai.workbox.util;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {

    private static final String PREF_NAME = "ai_workbox_prefs";
    private static final String KEY_API_URL = "api_url";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_API_MODEL = "api_model";
    private static final String KEY_BATTERY_OPT_IGNORED = "battery_opt_ignored";
    private static final String KEY_LAST_APK_PATH = "last_apk_path";

    private final SharedPreferences prefs;

    public PreferenceManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getApiUrl() {
        return prefs.getString(KEY_API_URL, "");
    }

    public void setApiUrl(String url) {
        prefs.edit().putString(KEY_API_URL, url).apply();
    }

    public String getApiKey() {
        return prefs.getString(KEY_API_KEY, "");
    }

    public void setApiKey(String key) {
        prefs.edit().putString(KEY_API_KEY, key).apply();
    }

    public String getApiModel() {
        return prefs.getString(KEY_API_MODEL, "");
    }

    public void setApiModel(String model) {
        prefs.edit().putString(KEY_API_MODEL, model).apply();
    }

    public boolean isBatteryOptIgnored() {
        return prefs.getBoolean(KEY_BATTERY_OPT_IGNORED, false);
    }

    public void setBatteryOptIgnored(boolean ignored) {
        prefs.edit().putBoolean(KEY_BATTERY_OPT_IGNORED, ignored).apply();
    }

    public String getLastApkPath() {
        return prefs.getString(KEY_LAST_APK_PATH, "");
    }

    public void setLastApkPath(String path) {
        prefs.edit().putString(KEY_LAST_APK_PATH, path).apply();
    }

    public boolean isApiConfigured() {
        String url = getApiUrl();
        String key = getApiKey();
        String model = getApiModel();
        return url != null && !url.isEmpty()
                && key != null && !key.isEmpty()
                && model != null && !model.isEmpty();
    }
}
