package com.ai.workbox.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class ShellExecutor {

    public static class ShellResult {
        public final int exitCode;
        public final String output;
        public final String error;

        public ShellResult(int exitCode, String output, String error) {
            this.exitCode = exitCode;
            this.output = output;
            this.error = error;
        }

        public boolean isSuccess() {
            return exitCode == 0;
        }
    }

    public static ShellResult execute(String command) {
        return execute(command, null);
    }

    public static ShellResult execute(String command, File workingDir) {
        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
            if (workingDir != null) {
                pb.directory(workingDir);
            }
            pb.redirectErrorStream(false);
            Process process = pb.start();

            BufferedReader outReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            BufferedReader errReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));

            StringBuilder output = new StringBuilder();
            String line;
            while ((line = outReader.readLine()) != null) {
                output.append(line).append("\n");
            }

            StringBuilder error = new StringBuilder();
            while ((line = errReader.readLine()) != null) {
                error.append(line).append("\n");
            }

            int exitCode = process.waitFor();
            outReader.close();
            errReader.close();

            return new ShellResult(exitCode, output.toString(), error.toString());
        } catch (Exception e) {
            return new ShellResult(-1, "", e.getMessage());
        }
    }

    public static ShellResult executeCommands(List<String> commands) {
        StringBuilder fullOutput = new StringBuilder();
        StringBuilder fullError = new StringBuilder();
        int lastExitCode = 0;

        for (String cmd : commands) {
            ShellResult result = execute(cmd);
            fullOutput.append(result.output);
            fullError.append(result.error);
            lastExitCode = result.exitCode;
            if (!result.isSuccess()) {
                return new ShellResult(lastExitCode, fullOutput.toString(), fullError.toString());
            }
        }

        return new ShellResult(lastExitCode, fullOutput.toString(), fullError.toString());
    }
}
