package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class TelegramModels {
    public static class TelegramBotConfig {
        private String id;
        private String name;
        private String botUsername;
        private long botId;
        private String projectId;
        private String projectName;
        private String webhookUrl;
        private String templateId;
        private String lastStatus;
        private long updatedAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getBotUsername() { return botUsername; }
        public void setBotUsername(String botUsername) { this.botUsername = botUsername; }
        public long getBotId() { return botId; }
        public void setBotId(long botId) { this.botId = botId; }
        public String getProjectId() { return projectId; }
        public void setProjectId(String projectId) { this.projectId = projectId; }
        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        public String getWebhookUrl() { return webhookUrl; }
        public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }
        public String getTemplateId() { return templateId; }
        public void setTemplateId(String templateId) { this.templateId = templateId; }
        public String getLastStatus() { return lastStatus; }
        public void setLastStatus(String lastStatus) { this.lastStatus = lastStatus; }
        public long getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class TelegramApiResponse<T> {
        @SerializedName("ok")
        private boolean ok;
        @SerializedName("result")
        private T result;
        @SerializedName("description")
        private String description;
        @SerializedName("error_code")
        private int errorCode;

        public boolean isOk() { return ok; }
        public T getResult() { return result; }
        public String getDescription() { return description; }
        public int getErrorCode() { return errorCode; }
    }

    public static class TelegramUser {
        @SerializedName("id")
        private long id;
        @SerializedName("is_bot")
        private boolean isBot;
        @SerializedName("first_name")
        private String firstName;
        @SerializedName("username")
        private String username;

        public long getId() { return id; }
        public boolean isBot() { return isBot; }
        public String getFirstName() { return firstName; }
        public String getUsername() { return username; }
    }

    public static class TelegramWebhookInfo {
        @SerializedName("url")
        private String url;
        @SerializedName("has_custom_certificate")
        private boolean hasCustomCertificate;
        @SerializedName("pending_update_count")
        private int pendingUpdateCount;
        @SerializedName("last_error_date")
        private long lastErrorDate;
        @SerializedName("last_error_message")
        private String lastErrorMessage;
        @SerializedName("max_connections")
        private int maxConnections;
        @SerializedName("allowed_updates")
        private List<String> allowedUpdates;

        public String getUrl() { return url; }
        public int getPendingUpdateCount() { return pendingUpdateCount; }
        public long getLastErrorDate() { return lastErrorDate; }
        public String getLastErrorMessage() { return lastErrorMessage; }
        public int getMaxConnections() { return maxConnections; }
    }

    public static class TelegramBotTemplate {
        private final String id;
        private final String title;
        private final String description;
        private final String commandsSummary;

        public TelegramBotTemplate(String id, String title, String description, String commandsSummary) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.commandsSummary = commandsSummary;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getCommandsSummary() { return commandsSummary; }
    }
}
