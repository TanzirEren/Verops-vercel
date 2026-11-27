package com.verops.jxs.model;

import java.util.ArrayList;
import java.util.List;

public class AppModels {

    public static class ApiLogEntry {
        private final long timestamp;
        private final String method;
        private final String endpoint;
        private final int statusCode;
        private final long durationMs;
        private final String rateLimitRemaining;
        private final String rateLimitReset;
        private final String summary;

        public ApiLogEntry(long timestamp, String method, String endpoint, int statusCode,
                           long durationMs, String rateLimitRemaining, String rateLimitReset, String summary) {
            this.timestamp = timestamp;
            this.method = method;
            this.endpoint = endpoint;
            this.statusCode = statusCode;
            this.durationMs = durationMs;
            this.rateLimitRemaining = rateLimitRemaining;
            this.rateLimitReset = rateLimitReset;
            this.summary = summary;
        }

        public long getTimestamp() { return timestamp; }
        public String getMethod() { return method; }
        public String getEndpoint() { return endpoint; }
        public int getStatusCode() { return statusCode; }
        public long getDurationMs() { return durationMs; }
        public String getRateLimitRemaining() { return rateLimitRemaining; }
        public String getRateLimitReset() { return rateLimitReset; }
        public String getSummary() { return summary; }
    }

    public static class AppNotification {
        private final String id;
        private final String title;
        private final String message;
        private final String severity; // INFO, SUCCESS, WARNING, ERROR
        private final long timestamp;
        private boolean read;

        public AppNotification(String id, String title, String message, String severity, long timestamp, boolean read) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.severity = severity;
            this.timestamp = timestamp;
            this.read = read;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getMessage() { return message; }
        public String getSeverity() { return severity; }
        public long getTimestamp() { return timestamp; }
        public boolean isRead() { return read; }
        public void setRead(boolean read) { this.read = read; }
    }

    public static class LocalProjectFile {
        private final String relativePath;
        private final byte[] bytes;
        private final String sha1;
        private final long size;

        public LocalProjectFile(String relativePath, byte[] bytes, String sha1, long size) {
            this.relativePath = relativePath;
            this.bytes = bytes;
            this.sha1 = sha1;
            this.size = size;
        }

        public String getRelativePath() { return relativePath; }
        public byte[] getBytes() { return bytes; }
        public String getSha1() { return sha1; }
        public long getSize() { return size; }
    }

    public static class PreflightConfig {
        private String projectName;
        private String framework;
        private String rootDirectory;
        private String buildCommand;
        private String outputDirectory;
        private String installCommand;
        private String target = "production";
        private final List<EnvVariable.UpsertEnvRequest> pendingEnvVars = new ArrayList<>();

        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        public String getFramework() { return framework; }
        public void setFramework(String framework) { this.framework = framework; }
        public String getRootDirectory() { return rootDirectory; }
        public void setRootDirectory(String rootDirectory) { this.rootDirectory = rootDirectory; }
        public String getBuildCommand() { return buildCommand; }
        public void setBuildCommand(String buildCommand) { this.buildCommand = buildCommand; }
        public String getOutputDirectory() { return outputDirectory; }
        public void setOutputDirectory(String outputDirectory) { this.outputDirectory = outputDirectory; }
        public String getInstallCommand() { return installCommand; }
        public void setInstallCommand(String installCommand) { this.installCommand = installCommand; }
        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }
        public List<EnvVariable.UpsertEnvRequest> getPendingEnvVars() { return pendingEnvVars; }
    }

    public static class BuildErrorDiagnosis {
        private final String title;
        private final String explanation;
        private final String recommendation;
        private final List<String> matchedLines;

        public BuildErrorDiagnosis(String title, String explanation, String recommendation, List<String> matchedLines) {
            this.title = title;
            this.explanation = explanation;
            this.recommendation = recommendation;
            this.matchedLines = matchedLines;
        }

        public String getTitle() { return title; }
        public String getExplanation() { return explanation; }
        public String getRecommendation() { return recommendation; }
        public List<String> getMatchedLines() { return matchedLines; }
    }
}
