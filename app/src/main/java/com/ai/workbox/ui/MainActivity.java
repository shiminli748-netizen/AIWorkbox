package com.ai.workbox.ui;
import com.ai.workbox.R;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {

    // Views
    private View shizukuStatusDot;
    private TextView shizukuStatusText;
    private TextView shizukuVersionText;
    private TextView shizukuGuideText;
    private Button btnActivateShizuku;
    private TextView tvApkPath;
    private Button btnSelectApk;
    private View progressSection;
    private TextView tvCurrentStep;
    private ProgressBar progressBar;
    private TextView tvProgressPercent;
    private TextView[] stepTextViews;
    private Button btnStart;
    private Button btnStop;
    private TextView tvLogPreview;
    private Button btnViewLog;

    private String selectedApkPath = "";
    private boolean isProcessing = false;

    private com.ai.workbox.util.PreferenceManager prefs;
    private com.ai.workbox.util.LogHelper logHelper;

    private static final int REQUEST_CODE_SELECT_APK = 1001;
    private static final int REQUEST_CODE_PERMISSIONS = 1002;

    private final BroadcastReceiver processReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action == null) return;

            if (com.ai.workbox.service.ProcessorService.BROADCAST_STEP.equals(action)) {
                int step = intent.getIntExtra(com.ai.workbox.service.ProcessorService.EXTRA_STEP, com.ai.workbox.model.ProcessStep.STEP_IDLE);
                int progress = intent.getIntExtra(com.ai.workbox.service.ProcessorService.EXTRA_PROGRESS, 0);
                String detail = intent.getStringExtra(com.ai.workbox.service.ProcessorService.EXTRA_DETAIL);
                updateStepUI(step, progress, detail);
            } else if (com.ai.workbox.service.ProcessorService.BROADCAST_LOG.equals(action)) {
                String log = intent.getStringExtra(com.ai.workbox.service.ProcessorService.EXTRA_LOG);
                updateLogPreview(log);
            } else if (com.ai.workbox.service.ProcessorService.BROADCAST_COMPLETE.equals(action)) {
                String output = intent.getStringExtra(com.ai.workbox.service.ProcessorService.EXTRA_OUTPUT);
                onProcessComplete(output);
            } else if (com.ai.workbox.service.ProcessorService.BROADCAST_ERROR.equals(action)) {
                String error = intent.getStringExtra(com.ai.workbox.service.ProcessorService.EXTRA_ERROR);
                onProcessError(error);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new com.ai.workbox.util.PreferenceManager(this);
        logHelper = new com.ai.workbox.util.LogHelper();

        initViews();
        setupClickListeners();
        requestPermissions();
        checkShizukuStatus();
    }

    private void initViews() {
        ImageView btnSettings = findViewById(R.id.btn_settings);
        btnSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
        });

        shizukuStatusDot = findViewById(R.id.shizuku_status_dot);
        shizukuStatusText = findViewById(R.id.shizuku_status_text);
        shizukuVersionText = findViewById(R.id.shizuku_version_text);
        shizukuGuideText = findViewById(R.id.shizuku_guide_text);
        btnActivateShizuku = findViewById(R.id.btn_activate_shizuku);
        tvApkPath = findViewById(R.id.tv_apk_path);
        btnSelectApk = findViewById(R.id.btn_select_apk);
        progressSection = findViewById(R.id.progress_section);
        tvCurrentStep = findViewById(R.id.tv_current_step);
        progressBar = findViewById(R.id.progress_bar);
        tvProgressPercent = findViewById(R.id.tv_progress_percent);
        stepTextViews = new TextView[]{
                findViewById(R.id.step_1),
                findViewById(R.id.step_2),
                findViewById(R.id.step_3),
                findViewById(R.id.step_4),
                findViewById(R.id.step_5),
                findViewById(R.id.step_6)
        };
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        tvLogPreview = findViewById(R.id.tv_log_preview);
        btnViewLog = findViewById(R.id.btn_view_log);

        // Restore last APK path
        String lastPath = prefs.getLastApkPath();
        if (!lastPath.isEmpty() && new File(lastPath).exists()) {
            selectedApkPath = lastPath;
            tvApkPath.setText(lastPath);
            btnStart.setEnabled(true);
        }
    }

    private void setupClickListeners() {
        btnActivateShizuku.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.setComponent(new android.content.ComponentName(
                        "moe.shizuku.privileged.api",
                        "moe.shizuku.privileged.api.MainActivity"));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "请先安装 Shizuku 应用", Toast.LENGTH_SHORT).show();
            }
        });

        btnSelectApk.setOnClickListener(v -> openFilePicker());
        btnStart.setOnClickListener(v -> startProcessing());
        btnStop.setOnClickListener(v -> stopProcessing());

        btnViewLog.setOnClickListener(v -> {
            Intent intent = new Intent(this, LogViewerActivity.class);
            String logPath = logHelper.getCurrentLogFilePath();
            if (logPath != null) {
                intent.putExtra("log_path", logPath);
            }
            startActivity(intent);
        });
    }

    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                }
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, REQUEST_CODE_PERMISSIONS);
            }
        }
    }

    private void checkShizukuStatus() {
        try {
            Class<?> shizukuClass = Class.forName("rikka.shizuku.Shizuku");
            int version = (int) shizukuClass.getMethod("getVersion").invoke(null);
            shizukuStatusDot.setBackgroundResource(R.drawable.bg_status_dot_green);
            shizukuStatusText.setText(R.string.shizuku_running);
            shizukuStatusText.setTextColor(getColor(R.color.status_green));
            shizukuVersionText.setText(getString(R.string.shizuku_version, String.valueOf(version / 100.0)));
            shizukuGuideText.setVisibility(View.GONE);
            btnActivateShizuku.setVisibility(View.GONE);
        } catch (Exception e) {
            shizukuStatusDot.setBackgroundResource(R.drawable.bg_status_dot_red);
            shizukuStatusText.setText(R.string.shizuku_not_running);
            shizukuStatusText.setTextColor(getColor(R.color.status_red));
            shizukuVersionText.setText("");
            shizukuGuideText.setVisibility(View.VISIBLE);
            btnActivateShizuku.setVisibility(View.VISIBLE);
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/vnd.android.package-archive");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, REQUEST_CODE_SELECT_APK);
        } catch (Exception e) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SELECT_APK && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                handleSelectedFile(uri);
            }
        }
    }

    private void handleSelectedFile(Uri uri) {
        try {
            String fileName = getFileName(uri);
            if (fileName == null || !fileName.endsWith(".apk")) {
                fileName = "selected.apk";
            }

            File inputFile = new File(com.ai.workbox.util.App.getInputPath(), fileName);
            File parentDir = inputFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }

            try (InputStream is = getContentResolver().openInputStream(uri);
                 FileOutputStream fos = new FileOutputStream(inputFile)) {
                if (is != null) {
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = is.read(buffer)) > 0) {
                        fos.write(buffer, 0, len);
                    }
                }
            }

            selectedApkPath = inputFile.getAbsolutePath();
            tvApkPath.setText(fileName);
            prefs.setLastApkPath(selectedApkPath);
            btnStart.setEnabled(true);

        } catch (Exception e) {
            Toast.makeText(this, "文件选择失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String getFileName(Uri uri) {
        String name = null;
        try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    name = cursor.getString(nameIndex);
                }
            }
        } catch (Exception e) {
            // Fallback
        }
        if (name == null) {
            String path = uri.getPath();
            if (path != null) {
                int lastSep = path.lastIndexOf('/');
                name = lastSep >= 0 ? path.substring(lastSep + 1) : path;
            }
        }
        return name;
    }

    private void startProcessing() {
        if (selectedApkPath.isEmpty()) {
            Toast.makeText(this, getString(R.string.no_apk_selected), Toast.LENGTH_SHORT).show();
            return;
        }

        isProcessing = true;
        progressSection.setVisibility(View.VISIBLE);
        btnStart.setVisibility(View.GONE);
        btnStop.setVisibility(View.VISIBLE);
        btnSelectApk.setEnabled(false);

        for (TextView tv : stepTextViews) {
            tv.setTextColor(getColor(R.color.text_hint));
        }

        Intent intent = new Intent(this, com.ai.workbox.service.ProcessorService.class);
        intent.setAction(com.ai.workbox.service.ProcessorService.ACTION_START);
        intent.putExtra(com.ai.workbox.service.ProcessorService.EXTRA_APK_PATH, selectedApkPath);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopProcessing() {
        Intent intent = new Intent(this, com.ai.workbox.service.ProcessorService.class);
        intent.setAction(com.ai.workbox.service.ProcessorService.ACTION_STOP);
        startService(intent);
        resetProcessingUI();
    }

    private void updateStepUI(int step, int progress, String detail) {
        runOnUiThread(() -> {
            tvCurrentStep.setText(detail != null ? detail : "");
            progressBar.setProgress(progress);
            tvProgressPercent.setText(progress + "%");

            if (step >= com.ai.workbox.model.ProcessStep.STEP_UNPACK && step <= com.ai.workbox.model.ProcessStep.STEP_SIGN) {
                for (int i = 0; i < stepTextViews.length; i++) {
                    if (i < step - 1) {
                        stepTextViews[i].setTextColor(getColor(R.color.status_green));
                    } else if (i == step - 1) {
                        stepTextViews[i].setTextColor(getColor(R.color.accent_blue));
                    } else {
                        stepTextViews[i].setTextColor(getColor(R.color.text_hint));
                    }
                }
            }

            if (step == com.ai.workbox.model.ProcessStep.STEP_DONE) {
                for (TextView tv : stepTextViews) {
                    tv.setTextColor(getColor(R.color.status_green));
                }
            } else if (step == com.ai.workbox.model.ProcessStep.STEP_ERROR) {
                int errorIdx = Math.min(progress, stepTextViews.length - 1);
                stepTextViews[errorIdx].setTextColor(getColor(R.color.status_red));
            }
        });
    }

    private void updateLogPreview(String log) {
        runOnUiThread(() -> {
            if (log != null) {
                String current = tvLogPreview.getText().toString();
                if (getString(R.string.log_empty).equals(current)) {
                    tvLogPreview.setText(log);
                } else {
                    tvLogPreview.setText(current + "\n" + log);
                }
                String text = tvLogPreview.getText().toString();
                String[] lines = text.split("\n");
                if (lines.length > 50) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = lines.length - 50; i < lines.length; i++) {
                        sb.append(lines[i]).append("\n");
                    }
                    tvLogPreview.setText(sb.toString());
                }
            }
        });
    }

    private void onProcessComplete(String outputPath) {
        runOnUiThread(() -> {
            isProcessing = false;
            resetProcessingUI();
            String msg = outputPath != null ?
                    getString(R.string.file_saved, outputPath) :
                    getString(R.string.step_done);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        });
    }

    private void onProcessError(String error) {
        runOnUiThread(() -> {
            isProcessing = false;
            resetProcessingUI();
            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
            builder.setTitle(getString(R.string.step_error));
            builder.setMessage(error != null ? error : "未知错误");
            builder.setPositiveButton(R.string.confirm, null);
            builder.show();
        });
    }

    private void resetProcessingUI() {
        btnStart.setVisibility(View.VISIBLE);
        btnStop.setVisibility(View.GONE);
        btnSelectApk.setEnabled(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkShizukuStatus();

        IntentFilter filter = new IntentFilter();
        filter.addAction(com.ai.workbox.service.ProcessorService.BROADCAST_STEP);
        filter.addAction(com.ai.workbox.service.ProcessorService.BROADCAST_LOG);
        filter.addAction(com.ai.workbox.service.ProcessorService.BROADCAST_COMPLETE);
        filter.addAction(com.ai.workbox.service.ProcessorService.BROADCAST_ERROR);
        registerReceiver(processReceiver, filter);
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(processReceiver);
        } catch (Exception e) {
            // Receiver not registered
        }
    }
}
