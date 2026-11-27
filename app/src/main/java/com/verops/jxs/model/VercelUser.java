package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;

public class VercelUser {
    @SerializedName("id")
    private String id;
    @SerializedName("username")
    private String username;
    @SerializedName("email")
    private String email;
    @SerializedName("name")
    private String name;
    @SerializedName("avatar")
    private String avatar;
    @SerializedName("defaultTeamId")
    private String defaultTeamId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getDefaultTeamId() { return defaultTeamId; }
    public void setDefaultTeamId(String defaultTeamId) { this.defaultTeamId = defaultTeamId; }

    public static class UserResponse {
        @SerializedName("user")
        private VercelUser user;

        public VercelUser getUser() { return user; }
        public void setUser(VercelUser user) { this.user = user; }
    }
}
