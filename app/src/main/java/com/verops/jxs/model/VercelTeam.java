package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class VercelTeam {
    @SerializedName("id")
    private String id;
    @SerializedName("slug")
    private String slug;
    @SerializedName("name")
    private String name;
    @SerializedName("avatar")
    private String avatar;
    @SerializedName("membership")
    private Membership membership;
    @SerializedName("billing")
    private Billing billing;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public Membership getMembership() { return membership; }
    public void setMembership(Membership membership) { this.membership = membership; }
    public Billing getBilling() { return billing; }
    public void setBilling(Billing billing) { this.billing = billing; }

    public static class Membership {
        @SerializedName("role")
        private String role;
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    public static class Billing {
        @SerializedName("plan")
        private String plan;
        public String getPlan() { return plan; }
        public void setPlan(String plan) { this.plan = plan; }
    }

    public static class TeamsResponse {
        @SerializedName("teams")
        private List<VercelTeam> teams;
        @SerializedName("pagination")
        private PaginationInfo pagination;

        public List<VercelTeam> getTeams() { return teams; }
        public void setTeams(List<VercelTeam> teams) { this.teams = teams; }
        public PaginationInfo getPagination() { return pagination; }
        public void setPagination(PaginationInfo pagination) { this.pagination = pagination; }
    }
}
