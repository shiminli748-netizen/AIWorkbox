package com.ai.workbox.util;

import android.app.Application;
import android.os.Environment;

import java.io.File;

public class App extends Application {

    private static App instance;

    public static App getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Application not initialized");
        }
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        initDirectories();
    }

    private void initDirectories() {
        String basePath = Environment.getExternalStorageDirectory().getAbsolutePath() + "/AIWorkbox";
        String[] dirs = {"input", "workspace", "output", "logs"};
        for (String dir : dirs) {
            File file = new File(basePath, dir);
            if (!file.exists()) {
                file.mkdirs();
            }
        }
    }

    public static String getBasePath() {
        return Environment.getExternalStorageDirectory().getAbsolutePath() + "/AIWorkbox";
    }

    public static String getInputPath() {
        return getBasePath() + "/input";
    }

    public static String getWorkspacePath() {
        return getBasePath() + "/workspace";
    }

    public static String getOutputPath() {
        return getBasePath() + "/output";
    }

    public static String getLogsPath() {
        return getBasePath() + "/logs";
    }
}
