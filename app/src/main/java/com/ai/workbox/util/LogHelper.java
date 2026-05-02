package com.ai.workbox.util;

import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LogHelper {

    private static final String TAG = "AIWorkbox";
    private final StringBuilder logBuilder;
    private String currentLogFilePath;

    public LogHelper() {
        logBuilder = new StringBuilder();
    }

    public void startNewLog(String apkName) {
        logBuilder.setLength(0);
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "log_" + apkName + "_" + timestamp + ".md";
        currentLogFilePath = App.getLogsPath() + "/" + fileName;

        appendLog("# AI Workbox 处理日志");
        appendLog("");
        appendLog("**APK**: " + apkName);
        appendLog("**时间**: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        appendLog("");
        appendLog("---");
        appendLog("");
    }

    public void appendLog(String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        String line = "[" + timestamp + "] " + message;
        Log.d(TAG, line);
        logBuilder.append(line).append("\n");
    }

    public void appendStep(String stepName, String detail) {
        appendLog("## " + stepName);
        appendLog(detail);
        appendLog("");
    }

    public void appendError(String error) {
        appendLog("**错误**: " + error);
    }

    public void appendSuccess(String message) {
        appendLog("**成功**: " + message);
    }

    public String getLogText() {
        return logBuilder.toString();
    }

    public String getRecentLog(int maxLines) {
        String[] lines = logBuilder.toString().split("\n");
        if (lines.length <= maxLines) {
            return logBuilder.toString();
        }
        StringBuilder sb = new StringBuilder();
        for (int i = lines.length - maxLines; i < lines.length; i++) {
            sb.append(lines[i]).append("\n");
        }
        return sb.toString();
    }

    public void saveLogToFile() {
        if (currentLogFilePath != null && logBuilder.length() > 0) {
            try {
                File file = new File(currentLogFilePath);
                File parentDir = file.getParentFile();
                if (parentDir != null && !parentDir.exists()) {
                    parentDir.mkdirs();
                }
                FileWriter writer = new FileWriter(file);
                writer.write(logBuilder.toString());
                writer.flush();
                writer.close();
            } catch (IOException e) {
                Log.e(TAG, "Failed to save log file", e);
            }
        }
    }

    public String readFullLog(String filePath) {
        StringBuilder sb = new StringBuilder();
        try {
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();
        } catch (IOException e) {
            sb.append("无法读取日志文件: ").append(e.getMessage());
        }
        return sb.toString();
    }

    public String getCurrentLogFilePath() {
        return currentLogFilePath;
    }
}
