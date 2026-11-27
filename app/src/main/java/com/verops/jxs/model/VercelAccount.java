package com.verops.jxs.model;

public class VercelAccount {
    private String id;
    private String label;
    private String userId;
    private String username;
    private String email;
    private String name;
    private String activeTeamId;
    private String activeTeamName;
    private String connectionStatus;
    private long lastVerifiedAt;
    private boolean demo;

    public VercelAccount() {}

    public VercelAccount(String id, String label, String userId, String username, String email, String name) {
        this.id = id;
        this.label = label;
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.name = name;
        this.connectionStatus = "CONNECTED";
        this.lastVerifiedAt = System.currentTimeMillis();
        this.demo = false;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getActiveTeamId() { return activeTeamId; }
    public void setActiveTeamId(String activeTeamId) { this.activeTeamId = activeTeamId; }

    public String getActiveTeamName() { return activeTeamName; }
    public void setActiveTeamName(String activeTeamName) { this.activeTeamName = activeTeamName; }

    public String getConnectionStatus() { return connectionStatus; }
    public void setConnectionStatus(String connectionStatus) { this.connectionStatus = connectionStatus; }

    public long getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(long lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }

    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }

    public String getDisplayScope() {
        if (activeTeamName != null && !activeTeamName.isEmpty()) {
            return activeTeamName;
        }
        return "Personal Account";
    }
}
