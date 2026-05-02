package com.ai.workbox.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import com.ai.workbox.R;
import com.ai.workbox.util.LogHelper;

import java.io.File;

public class LogViewerActivity extends Activity {

    private TextView tvFullLog;
    private LogHelper logHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_log_viewer);

        logHelper = new LogHelper();
        tvFullLog = findViewById(R.id.tv_full_log);

        ImageView btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        loadLog();
    }

    private void loadLog() {
        String logPath = getIntent().getStringExtra("log_path");
        if (logPath != null && new File(logPath).exists()) {
            String content = logHelper.readFullLog(logPath);
            tvFullLog.setText(content);
        } else {
            File logDir = new File(com.ai.workbox.util.App.getLogsPath());
            if (logDir.exists() && logDir.isDirectory()) {
                File[] logFiles = logDir.listFiles((dir, name) -> name.endsWith(".md"));
                if (logFiles != null && logFiles.length > 0) {
                    File latest = logFiles[0];
                    for (File f : logFiles) {
                        if (f.lastModified() > latest.lastModified()) {
                            latest = f;
                        }
                    }
                    String content = logHelper.readFullLog(latest.getAbsolutePath());
                    tvFullLog.setText(content);
                    return;
                }
            }
            tvFullLog.setText(R.string.log_empty);
        }
    }
}
