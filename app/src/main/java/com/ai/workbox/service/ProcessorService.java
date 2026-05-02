package com.ai.workbox.service;
import com.ai.workbox.R;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;


import com.ai.workbox.model.ProcessStep;
import com.ai.workbox.util.ApkProcessor;
import com.ai.workbox.util.LogHelper;

public class ProcessorService extends Service {

    public static final String ACTION_START = "com.ai.workbox.action.START";
    public static final String ACTION_STOP = "com.ai.workbox.action.STOP";
    public static final String EXTRA_APK_PATH = "apk_path";

    public static final String BROADCAST_STEP = "com.ai.workbox.broadcast.STEP";
    public static final String BROADCAST_LOG = "com.ai.workbox.broadcast.LOG";
    public static final String BROADCAST_COMPLETE = "com.ai.workbox.broadcast.COMPLETE";
    public static final String BROADCAST_ERROR = "com.ai.workbox.broadcast.ERROR";

    public static final String EXTRA_STEP = "step";
    public static final String EXTRA_PROGRESS = "progress";
    public static final String EXTRA_DETAIL = "detail";
    public static final String EXTRA_LOG = "log";
    public static final String EXTRA_OUTPUT = "output";
    public static final String EXTRA_ERROR = "error";

    private static final String CHANNEL_ID = "ai_workbox_processor";
    private static final int NOTIFICATION_ID = 1001;

    private ApkProcessor processor;
    private LogHelper logHelper;
    private volatile boolean isProcessing = false;

    @Override
    public void onCreate() {
        super.onCreate();
        logHelper = new LogHelper();
        processor = new ApkProcessor(logHelper);
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "APK处理服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setShowBadge(false);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification(String step) {
        Intent intent = new Intent(this, com.ai.workbox.ui.MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        builder.setContentTitle("AI Workbox 正在运行")
                .setContentText(step != null ? step : "正在处理 APK 文件…")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentIntent(pendingIntent)
                .setOngoing(true);

        return builder.build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopProcessing();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(action) && !isProcessing) {
            String apkPath = intent.getStringExtra(EXTRA_APK_PATH);
            startForeground(NOTIFICATION_ID, buildNotification("准备处理..."));
            startProcessing(apkPath);
        }

        return START_STICKY;
    }

    private void startProcessing(String apkPath) {
        isProcessing = true;
        new Thread(() -> {
            processor.processApk(apkPath, new ApkProcessor.ProcessCallback() {
                @Override
                public void onStepChanged(ProcessStep step) {
                    NotificationManager manager = getSystemService(NotificationManager.class);
                    if (manager != null) {
                        manager.notify(NOTIFICATION_ID, buildNotification(step.getStepName()));
                    }
                    Intent broadcast = new Intent(BROADCAST_STEP);
                    broadcast.putExtra(EXTRA_STEP, step.getCurrentStep());
                    broadcast.putExtra(EXTRA_PROGRESS, step.getProgress());
                    broadcast.putExtra(EXTRA_DETAIL, step.getStepDetail());
                    sendBroadcast(broadcast);
                }

                @Override
                public void onLogUpdated(String log) {
                    Intent broadcast = new Intent(BROADCAST_LOG);
                    broadcast.putExtra(EXTRA_LOG, log);
                    sendBroadcast(broadcast);
                }

                @Override
                public void onComplete(String outputPath) {
                    isProcessing = false;
                    Intent broadcast = new Intent(BROADCAST_COMPLETE);
                    broadcast.putExtra(EXTRA_OUTPUT, outputPath);
                    sendBroadcast(broadcast);
                    stopForeground(true);
                    stopSelf();
                }

                @Override
                public void onError(String error) {
                    isProcessing = false;
                    Intent broadcast = new Intent(BROADCAST_ERROR);
                    broadcast.putExtra(EXTRA_ERROR, error);
                    sendBroadcast(broadcast);
                    stopForeground(true);
                    stopSelf();
                }
            });
        }).start();
    }

    private void stopProcessing() {
        if (processor != null) {
            processor.cancel();
        }
        isProcessing = false;
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (processor != null) {
            processor.cancel();
        }
        isProcessing = false;
    }

    
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
