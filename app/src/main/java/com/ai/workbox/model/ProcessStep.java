package com.ai.workbox.model;

public class ProcessStep {

    public static final int STEP_IDLE = 0;
    public static final int STEP_UNPACK = 1;
    public static final int STEP_DEX_SPLIT = 2;
    public static final int STEP_ANALYZE = 3;
    public static final int STEP_MODIFY = 4;
    public static final int STEP_REPACK = 5;
    public static final int STEP_SIGN = 6;
    public static final int STEP_DONE = 7;
    public static final int STEP_ERROR = -1;

    private int currentStep;
    private int progress;
    private String stepDetail;
    private String apkPath;
    private String apkName;

    public ProcessStep() {
        this.currentStep = STEP_IDLE;
        this.progress = 0;
        this.stepDetail = "";
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public void setCurrentStep(int currentStep) {
        this.currentStep = currentStep;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
    }

    public String getStepDetail() {
        return stepDetail != null ? stepDetail : "";
    }

    public void setStepDetail(String stepDetail) {
        this.stepDetail = stepDetail;
    }

    public String getApkPath() {
        return apkPath != null ? apkPath : "";
    }

    public void setApkPath(String apkPath) {
        this.apkPath = apkPath;
        if (apkPath != null && !apkPath.isEmpty()) {
            int lastSep = apkPath.lastIndexOf('/');
            this.apkName = lastSep >= 0 ? apkPath.substring(lastSep + 1) : apkPath;
            if (this.apkName.endsWith(".apk")) {
                this.apkName = this.apkName.substring(0, this.apkName.length() - 4);
            }
        }
    }

    public String getApkName() {
        return apkName != null ? apkName : "unknown";
    }

    public String getStepName() {
        switch (currentStep) {
            case STEP_IDLE: return "等待开始";
            case STEP_UNPACK: return "解包中";
            case STEP_DEX_SPLIT: return "DEX拆分中";
            case STEP_ANALYZE: return "AI分析中";
            case STEP_MODIFY: return "执行修改中";
            case STEP_REPACK: return "重新打包中";
            case STEP_SIGN: return "签名中";
            case STEP_DONE: return "处理完成";
            case STEP_ERROR: return "处理失败";
            default: return "未知步骤";
        }
    }

    public int getStepIndex() {
        if (currentStep >= STEP_UNPACK && currentStep <= STEP_SIGN) {
            return currentStep;
        }
        return 0;
    }

    public int getTotalSteps() {
        return 6;
    }

    public int getOverallProgress() {
        if (currentStep == STEP_DONE) return 100;
        if (currentStep == STEP_ERROR) return progress;
        if (currentStep == STEP_IDLE) return 0;
        int stepProgress = (currentStep - 1) * 100 / getTotalSteps();
        int stepContribution = progress * 100 / (getTotalSteps() * 100);
        return Math.min(99, stepProgress + stepContribution);
    }
}
