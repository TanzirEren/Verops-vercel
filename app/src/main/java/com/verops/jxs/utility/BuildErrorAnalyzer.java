package com.verops.jxs.utility;

import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.DeploymentEvent;
import java.util.ArrayList;
import java.util.List;

public final class BuildErrorAnalyzer {
    private BuildErrorAnalyzer() {}

    public static AppModels.BuildErrorDiagnosis analyze(List<DeploymentEvent> events, String deploymentErrorMsg) {
        List<String> matched = new ArrayList<>();
        StringBuilder fullText = new StringBuilder();
        if (deploymentErrorMsg != null) {
            fullText.append(deploymentErrorMsg).append("\n");
        }
        if (events != null) {
            for (DeploymentEvent ev : events) {
                String line = ev.getText();
                if (line != null && !line.isEmpty()) {
                    fullText.append(line).append("\n");
                    if (ev.isErrorEvent() && matched.size() < 12) {
                        matched.add(line);
                    }
                }
            }
        }
        String lower = fullText.toString().toLowerCase();

        if (lower.contains("cannot find module") || lower.contains("module_not_found") || lower.contains("err_pnpm")) {
            return new AppModels.BuildErrorDiagnosis(
                    "Missing Dependency or Lockfile Mismatch",
                    "The build failed because a required package could not be resolved during install or bundling.",
                    "Ensure package.json dependencies are declared (not only devDependencies if needed at runtime), commit an up-to-date lockfile, or verify the installCommand in Project Settings.",
                    matched
            );
        }
        if (lower.contains("javascript heap out of memory") || lower.contains("out of memory") || lower.contains("sigkill")) {
            return new AppModels.BuildErrorDiagnosis(
                    "Build Container Out of Memory",
                    "The bundler or compiler exceeded available build container RAM.",
                    "Reduce bundle/typecheck memory footprint, enable incremental builds, or add NODE_OPTIONS=--max-old-space-size=4096 in Environment Variables before redeploying.",
                    matched
            );
        }
        if (lower.contains("enoent") && lower.contains("package.json")) {
            return new AppModels.BuildErrorDiagnosis(
                    "Incorrect Root Directory (package.json Not Found)",
                    "Vercel could not locate package.json at the configured Root Directory.",
                    "Open Project Settings or Deployment Preflight and update Root Directory to the subfolder containing package.json.",
                    matched
            );
        }
        if (lower.contains("env") && (lower.contains("missing") || lower.contains("undefined") || lower.contains("required"))) {
            return new AppModels.BuildErrorDiagnosis(
                    "Missing Required Environment Variable",
                    "Your application build expects an environment variable that is unset or not targeted to this environment.",
                    "Open Environment Variable Manager, verify the variable exists for Production/Preview, and trigger a fresh Redeploy.",
                    matched
            );
        }
        if (lower.contains("command") && lower.contains("exited with 1")) {
            return new AppModels.BuildErrorDiagnosis(
                    "Build Script Exited With Code 1",
                    "The configured build command returned a non-zero exit code (commonly TypeScript, ESLint, or framework compilation errors).",
                    "Inspect the highlighted stderr lines below, fix the failing compile/lint check, or review Build Command in Project Settings.",
                    matched
            );
        }
        if (lower.contains("output directory") || lower.contains("no output directory")) {
            return new AppModels.BuildErrorDiagnosis(
                    "Missing Output Directory",
                    "Vercel finished building but could not find the configured Output Directory (e.g., dist, build, .next).",
                    "Verify Framework Preset and Output Directory in Project Settings before redeploying.",
                    matched
            );
        }

        return new AppModels.BuildErrorDiagnosis(
                "Deployment Build Error",
                deploymentErrorMsg != null && !deploymentErrorMsg.isEmpty()
                        ? deploymentErrorMsg
                        : "The deployment stopped before reaching READY state.",
                "Review the filtered error lines below, check Environment Variables and Project Settings, and share a redacted diagnostic report if needed.",
                matched
        );
    }
}
