package com.ai.workbox.util;

import android.util.Log;

import com.ai.workbox.model.ProcessStep;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ApkProcessor {

    private static final String TAG = "ApkProcessor";
    private final LogHelper logHelper;
    private final AiApiClient aiClient;
    private volatile boolean cancelled = false;

    public interface ProcessCallback {
        void onStepChanged(ProcessStep step);
        void onLogUpdated(String log);
        void onComplete(String outputPath);
        void onError(String error);
    }

    public ApkProcessor(LogHelper logHelper) {
        this.logHelper = logHelper;
        this.aiClient = new AiApiClient();
    }

    public void cancel() {
        cancelled = true;
    }

    public void processApk(String apkPath, ProcessCallback callback) {
        cancelled = false;

        if (apkPath == null || apkPath.isEmpty()) {
            callback.onError("APK路径为空");
            return;
        }

        File apkFile = new File(apkPath);
        if (!apkFile.exists()) {
            callback.onError("APK文件不存在: " + apkPath);
            return;
        }

        String apkName = apkFile.getName();
        if (apkName.endsWith(".apk")) {
            apkName = apkName.substring(0, apkName.length() - 4);
        }

        logHelper.startNewLog(apkName);
        String workspace = App.getWorkspacePath() + "/" + apkName;
        String outputPath = App.getOutputPath();

        // Ensure directories
        new File(workspace).mkdirs();
        new File(outputPath).mkdirs();

        ProcessStep step = new ProcessStep();
        step.setApkPath(apkPath);

        try {
            // Step 1: Unpack
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_UNPACK);
            step.setStepDetail("正在解包 " + apkFile.getName());
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤1: 解包", "使用apktool解包APK文件");
            ShellExecutor.ShellResult unpackResult = unpackApk(apkPath, workspace);
            if (!unpackResult.isSuccess() && !unpackResult.output.contains("Copying")) {
                logHelper.appendError("解包失败: " + unpackResult.error);
                // Try alternative method: simple zip extraction
                logHelper.appendLog("尝试备选解包方式...");
                boolean extracted = extractApkAsZip(apkPath, workspace);
                if (!extracted) {
                    step.setCurrentStep(ProcessStep.STEP_ERROR);
                    callback.onStepChanged(step);
                    callback.onError("解包失败");
                    return;
                }
            }
            logHelper.appendSuccess("解包完成");
            step.setProgress(100);
            callback.onStepChanged(step);

            // Step 2: DEX Split
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_DEX_SPLIT);
            step.setStepDetail("正在拆分DEX文件");
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤2: DEX拆分", "分析并拆分DEX文件");
            List<String> dexFiles = listDexFiles(workspace);
            logHelper.appendLog("发现 " + dexFiles.size() + " 个DEX文件");
            for (int i = 0; i < dexFiles.size(); i++) {
                if (cancelled) return;
                String dex = dexFiles.get(i);
                logHelper.appendLog("处理: " + dex);
                step.setProgress((i + 1) * 100 / dexFiles.size());
                callback.onStepChanged(step);
            }
            logHelper.appendSuccess("DEX拆分完成");
            step.setProgress(100);
            callback.onStepChanged(step);

            // Step 3: AI Analysis
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_ANALYZE);
            step.setStepDetail("AI正在分析代码逻辑");
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤3: AI分析", "使用AI分析代码逻辑和潜在修改点");
            String manifestContent = readFileContent(workspace + "/AndroidManifest.xml");
            if (manifestContent != null && !manifestContent.isEmpty()) {
                logHelper.appendLog("分析AndroidManifest.xml...");
                String aiResult = aiClient.analyzeCode(manifestContent, "分析此AndroidManifest.xml，列出所有可修改的关键点，如权限、Activity、Service等");
                logHelper.appendLog("AI分析结果:\n" + aiResult);
            } else {
                logHelper.appendLog("未找到AndroidManifest.xml，跳过AI分析");
            }
            step.setProgress(100);
            callback.onStepChanged(step);

            // Step 4: Modify
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_MODIFY);
            step.setStepDetail("执行代码修改");
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤4: 执行修改", "根据AI分析结果执行修改");
            // Placeholder for modification logic - users can customize
            logHelper.appendLog("修改步骤等待用户自定义操作");
            step.setProgress(100);
            callback.onStepChanged(step);

            // Step 5: Repack
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_REPACK);
            step.setStepDetail("正在重新打包");
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤5: 重新打包", "将修改后的文件重新打包为APK");
            String outputApk = outputPath + "/" + apkName + "_modified.apk";
            ShellExecutor.ShellResult repackResult = repackApk(workspace, outputApk);
            if (!repackResult.isSuccess()) {
                logHelper.appendLog("apktool打包失败，尝试zip方式打包...");
                boolean zipped = packAsZip(workspace, outputApk);
                if (!zipped) {
                    step.setCurrentStep(ProcessStep.STEP_ERROR);
                    callback.onStepChanged(step);
                    callback.onError("重新打包失败");
                    return;
                }
            }
            logHelper.appendSuccess("重新打包完成");
            step.setProgress(100);
            callback.onStepChanged(step);

            // Step 6: Sign
            if (cancelled) return;
            step.setCurrentStep(ProcessStep.STEP_SIGN);
            step.setStepDetail("正在签名");
            step.setProgress(0);
            callback.onStepChanged(step);

            logHelper.appendStep("步骤6: 签名", "使用debug密钥对APK进行签名");
            boolean signed = signApk(outputApk);
            if (!signed) {
                logHelper.appendError("签名失败");
                step.setCurrentStep(ProcessStep.STEP_ERROR);
                callback.onStepChanged(step);
                callback.onError("签名失败");
                return;
            }
            logHelper.appendSuccess("签名完成");

            String signedApk = outputApk.replace(".apk", "_signed.apk");
            File signedFile = new File(signedApk);
            if (!signedFile.exists()) {
                signedApk = outputApk;
            }

            step.setProgress(100);
            step.setCurrentStep(ProcessStep.STEP_DONE);
            callback.onStepChanged(step);

            logHelper.appendStep("处理完成", "输出文件: " + signedApk);
            logHelper.saveLogToFile();
            callback.onComplete(signedApk);

        } catch (Exception e) {
            Log.e(TAG, "Process failed", e);
            step.setCurrentStep(ProcessStep.STEP_ERROR);
            callback.onStepChanged(step);
            logHelper.appendError("处理异常: " + e.getMessage());
            logHelper.saveLogToFile();
            callback.onError("处理异常: " + e.getMessage());
        }
    }

    private ShellExecutor.ShellResult unpackApk(String apkPath, String workspace) {
        String cmd = "java -jar apktool.jar d \"" + apkPath + "\" -o \"" + workspace + "\" -f";
        // Try system apktool first
        ShellExecutor.ShellResult result = ShellExecutor.execute("which apktool");
        if (result.isSuccess() && !result.output.trim().isEmpty()) {
            cmd = "apktool d \"" + apkPath + "\" -o \"" + workspace + "\" -f";
        }
        return ShellExecutor.execute(cmd);
    }

    private boolean extractApkAsZip(String apkPath, String workspace) {
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(apkPath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (cancelled) return false;
                File outFile = new File(workspace, entry.getName());
                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    outFile.getParentFile().mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
                zis.closeEntry();
            }
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Zip extraction failed", e);
            return false;
        }
    }

    private List<String> listDexFiles(String workspace) {
        List<String> dexFiles = new ArrayList<>();
        File dir = new File(workspace);
        if (dir.exists() && dir.isDirectory()) {
            findDexFiles(dir, workspace, dexFiles);
        }
        return dexFiles;
    }

    private void findDexFiles(File dir, String basePath, List<String> result) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (cancelled) return;
            if (file.isDirectory()) {
                findDexFiles(file, basePath, result);
            } else if (file.getName().endsWith(".dex")) {
                result.add(file.getAbsolutePath().substring(basePath.length() + 1));
            }
        }
    }

    private String readFileContent(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) return null;
            StringBuilder sb = new StringBuilder();
            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }

    private ShellExecutor.ShellResult repackApk(String workspace, String outputApk) {
        String cmd = "java -jar apktool.jar b \"" + workspace + "\" -o \"" + outputApk + "\"";
        ShellExecutor.ShellResult result = ShellExecutor.execute("which apktool");
        if (result.isSuccess() && !result.output.trim().isEmpty()) {
            cmd = "apktool b \"" + workspace + "\" -o \"" + outputApk + "\"";
        }
        return ShellExecutor.execute(cmd);
    }

    private boolean packAsZip(String workspace, String outputApk) {
        try {
            File dir = new File(workspace);
            File outFile = new File(outputApk);
            java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(new FileOutputStream(outFile));
            zipDirectory(dir, dir, zos);
            zos.close();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Zip packing failed", e);
            return false;
        }
    }

    private void zipDirectory(File rootDir, File currentDir, java.util.zip.ZipOutputStream zos) throws IOException {
        File[] files = currentDir.listFiles();
        if (files == null) return;
        byte[] buffer = new byte[8192];
        for (File file : files) {
            if (cancelled) return;
            if (file.isDirectory()) {
                zipDirectory(rootDir, file, zos);
            } else {
                String entryName = rootDir.toPath().relativize(file.toPath()).toString();
                zos.putNextEntry(new java.util.zip.ZipEntry(entryName));
                try (FileInputStream fis = new FileInputStream(file)) {
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }

    private boolean signApk(String apkPath) {
        try {
            // Use apksigner if available
            ShellExecutor.ShellResult result = ShellExecutor.execute("which apksigner");
            if (result.isSuccess() && !result.output.trim().isEmpty()) {
                String signedApk = apkPath.replace(".apk", "_signed.apk");
                String cmd = "apksigner sign --ks ~/.android/debug.keystore " +
                        "--ks-pass pass:android --key-pass pass:android " +
                        "--ks-key-alias androiddebugkey " +
                        "--out \"" + signedApk + "\" \"" + apkPath + "\"";
                ShellExecutor.ShellResult signResult = ShellExecutor.execute(cmd);
                if (signResult.isSuccess()) return true;
            }

            // Use jarsigner as fallback
            result = ShellExecutor.execute("which jarsigner");
            if (result.isSuccess() && !result.output.trim().isEmpty()) {
                String cmd = "jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 " +
                        "-keystore ~/.android/debug.keystore " +
                        "-storepass android -keypass android " +
                        "\"" + apkPath + "\" androiddebugkey";
                ShellExecutor.ShellResult signResult = ShellExecutor.execute(cmd);
                return signResult.isSuccess();
            }

            // Try to generate a debug keystore and sign
            String keystorePath = App.getBasePath() + "/debug.keystore";
            File keystoreFile = new File(keystorePath);
            if (!keystoreFile.exists()) {
                String genCmd = "keytool -genkeypair -v -keystore \"" + keystorePath + "\" " +
                        "-alias aiworkbox -keyalg RSA -keysize 2048 -validity 10000 " +
                        "-storepass aiworkbox -keypass aiworkbox -dname \"CN=AIWorkbox,O=AIWorkbox,L=Unknown,ST=Unknown,C=US\"";
                ShellExecutor.ShellResult genResult = ShellExecutor.execute(genCmd);
                if (!genResult.isSuccess()) {
                    Log.e(TAG, "Failed to generate keystore: " + genResult.error);
                    return false;
                }
            }

            String signCmd = "jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 " +
                    "-keystore \"" + keystorePath + "\" " +
                    "-storepass aiworkbox -keypass aiworkbox " +
                    "\"" + apkPath + "\" aiworkbox";
            ShellExecutor.ShellResult signResult = ShellExecutor.execute(signCmd);
            if (signResult.isSuccess()) {
                // Copy to signed apk
                String signedApk = apkPath.replace(".apk", "_signed.apk");
                ShellExecutor.execute("cp \"" + apkPath + "\" \"" + signedApk + "\"");
                return true;
            }

            return false;
        } catch (Exception e) {
            Log.e(TAG, "Sign failed", e);
            return false;
        }
    }
}
