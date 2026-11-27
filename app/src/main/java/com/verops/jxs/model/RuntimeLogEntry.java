package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class RuntimeLogEntry {
    @SerializedName("id")
    private String id;
    @SerializedName("timestampInMs")
    private long timestampInMs;
    @SerializedName("level")
    private String level;
    @SerializedName("message")
    private String message;
    @SerializedName("requestMethod")
    private String requestMethod;
    @SerializedName("requestPath")
    private String requestPath;
    @SerializedName("responseStatusCode")
    private int responseStatusCode;
    @SerializedName("domain")
    private String domain;
    @SerializedName("source")
    private String source;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public long getTimestampInMs() { return timestampInMs; }
    public void setTimestampInMs(long timestampInMs) { this.timestampInMs = timestampInMs; }
    public String getLevel() { return level != null ? level : "info"; }
    public void setLevel(String level) { this.level = level; }
    public String getMessage() { return message != null ? message : ""; }
    public void setMessage(String message) { this.message = message; }
    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }
    public String getRequestPath() { return requestPath; }
    public void setRequestPath(String requestPath) { this.requestPath = requestPath; }
    public int getResponseStatusCode() { return responseStatusCode; }
    public void setResponseStatusCode(int responseStatusCode) { this.responseStatusCode = responseStatusCode; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public static class RuntimeLogsResponse {
        @SerializedName("logs")
        private List<RuntimeLogEntry> logs;
        public List<RuntimeLogEntry> getLogs() { return logs; }
        public void setLogs(List<RuntimeLogEntry> logs) { this.logs = logs; }
    }
}
