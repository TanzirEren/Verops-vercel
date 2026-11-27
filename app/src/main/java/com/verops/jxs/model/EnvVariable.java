package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class EnvVariable {
    @SerializedName("id")
    private String id;
    @SerializedName("key")
    private String key;
    @SerializedName("value")
    private String value;
    @SerializedName("type")
    private String type; // encrypted, plain, secret, sensitive
    @SerializedName("target")
    private List<String> target;
    @SerializedName("gitBranch")
    private String gitBranch;
    @SerializedName("updatedAt")
    private long updatedAt;
    @SerializedName("createdAt")
    private long createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public String getType() { return type != null ? type : "encrypted"; }
    public void setType(String type) { this.type = type; }
    public List<String> getTarget() { return target; }
    public void setTarget(List<String> target) { this.target = target; }
    public String getGitBranch() { return gitBranch; }
    public void setGitBranch(String gitBranch) { this.gitBranch = gitBranch; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isSensitiveOrMasked() {
        String t = getType().toLowerCase();
        return "sensitive".equals(t) || "secret".equals(t) || value == null || value.isEmpty() || value.startsWith("••••");
    }

    public String getDisplayValue() {
        if ("sensitive".equalsIgnoreCase(getType()) || "secret".equalsIgnoreCase(getType())) {
            return "•••••••••••• (Protected Secret)";
        }
        if (value == null || value.isEmpty()) {
            return "•••••••• (Masked by Vercel API)";
        }
        return value;
    }

    public static class EnvVarsResponse {
        @SerializedName("envs")
        private List<EnvVariable> envs;
        @SerializedName("pagination")
        private PaginationInfo pagination;

        public List<EnvVariable> getEnvs() { return envs; }
        public void setEnvs(List<EnvVariable> envs) { this.envs = envs; }
        public PaginationInfo getPagination() { return pagination; }
        public void setPagination(PaginationInfo pagination) { this.pagination = pagination; }
    }

    public static class UpsertEnvRequest {
        @SerializedName("key")
        private String key;
        @SerializedName("value")
        private String value;
        @SerializedName("type")
        private String type;
        @SerializedName("target")
        private List<String> target;
        @SerializedName("gitBranch")
        private String gitBranch;

        public UpsertEnvRequest(String key, String value, String type, List<String> target, String gitBranch) {
            this.key = key;
            this.value = value;
            this.type = type;
            this.target = target;
            this.gitBranch = (gitBranch != null && !gitBranch.trim().isEmpty()) ? gitBranch.trim() : null;
        }

        public String getKey() { return key; }
        public String getValue() { return value; }
        public String getType() { return type; }
        public List<String> getTarget() { return target; }
        public String getGitBranch() { return gitBranch; }
    }
}
