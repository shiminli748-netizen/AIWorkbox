package com.ai.workbox.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.ai.workbox.R;
import com.ai.workbox.util.PreferenceManager;

public class SettingsActivity extends Activity {

    private PreferenceManager prefs;
    private EditText etApiUrl;
    private EditText etApiKey;
    private EditText etApiModel;
    private Switch switchBatteryOpt;
    private TextView tvVersion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PreferenceManager(this);
        initViews();
        loadSettings();
        setupClickListeners();
    }

    private void initViews() {
        ImageView btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        etApiUrl = findViewById(R.id.et_api_url);
        etApiKey = findViewById(R.id.et_api_key);
        etApiModel = findViewById(R.id.et_api_model);
        switchBatteryOpt = findViewById(R.id.switch_battery_opt);
        tvVersion = findViewById(R.id.tv_version);
        Button btnSave = findViewById(R.id.btn_save_settings);

        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            tvVersion.setText(getString(R.string.version_info, versionName));
        } catch (Exception e) {
            tvVersion.setText(getString(R.string.version_info, "1.0.0"));
        }

        switchBatteryOpt.setChecked(prefs.isBatteryOptIgnored());
    }

    private void loadSettings() {
        String apiUrl = prefs.getApiUrl();
        String apiKey = prefs.getApiKey();
        String apiModel = prefs.getApiModel();

        if (!apiUrl.isEmpty()) etApiUrl.setText(apiUrl);
        if (!apiKey.isEmpty()) etApiKey.setText(apiKey);
        if (!apiModel.isEmpty()) etApiModel.setText(apiModel);
    }

    private void setupClickListeners() {
        Button btnSave = findViewById(R.id.btn_save_settings);
        btnSave.setOnClickListener(v -> saveSettings());

        switchBatteryOpt.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                requestIgnoreBatteryOptimization();
            }
            prefs.setBatteryOptIgnored(isChecked);
        });
    }

    private void saveSettings() {
        String apiUrl = etApiUrl.getText() != null ? etApiUrl.getText().toString().trim() : "";
        String apiKey = etApiKey.getText() != null ? etApiKey.getText().toString().trim() : "";
        String apiModel = etApiModel.getText() != null ? etApiModel.getText().toString().trim() : "";

        prefs.setApiUrl(apiUrl);
        prefs.setApiKey(apiKey);
        prefs.setApiModel(apiModel);

        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void requestIgnoreBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                    startActivity(intent);
                }
            }
        }
    }
}
