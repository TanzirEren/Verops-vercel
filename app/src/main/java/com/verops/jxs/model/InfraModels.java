package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class InfraModels {

    public static class WebhookItem {
        @SerializedName("id")
        private String id;
        @SerializedName("url")
        private String url;
        @SerializedName("events")
        private List<String> events;
        @SerializedName("projectIds")
        private List<String> projectIds;
        @SerializedName("createdAt")
        private long createdAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public List<String> getEvents() { return events; }
        public void setEvents(List<String> events) { this.events = events; }
        public List<String> getProjectIds() { return projectIds; }
        public void setProjectIds(List<String> projectIds) { this.projectIds = projectIds; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateWebhookRequest {
        @SerializedName("url")
        private String url;
        @SerializedName("events")
        private List<String> events;
        @SerializedName("projectIds")
        private List<String> projectIds;

        public CreateWebhookRequest(String url, List<String> events, List<String> projectIds) {
            this.url = url;
            this.events = events;
            this.projectIds = projectIds;
        }
    }

    public static class FirewallConfig {
        @SerializedName("firewallEnabled")
        private boolean firewallEnabled;
        @SerializedName("attackModeEnabled")
        private boolean attackModeEnabled;
        @SerializedName("rules")
        private List<FirewallRule> rules;
        @SerializedName("ips")
        private List<FirewallIpRule> ips;
        @SerializedName("version")
        private String version;

        public boolean isFirewallEnabled() { return firewallEnabled; }
        public void setFirewallEnabled(boolean firewallEnabled) { this.firewallEnabled = firewallEnabled; }
        public boolean isAttackModeEnabled() { return attackModeEnabled; }
        public void setAttackModeEnabled(boolean attackModeEnabled) { this.attackModeEnabled = attackModeEnabled; }
        public List<FirewallRule> getRules() { return rules; }
        public void setRules(List<FirewallRule> rules) { this.rules = rules; }
        public List<FirewallIpRule> getIps() { return ips; }
        public void setIps(List<FirewallIpRule> ips) { this.ips = ips; }
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
    }

    public static class FirewallRule {
        @SerializedName("id")
        private String id;
        @SerializedName("name")
        private String name;
        @SerializedName("description")
        private String description;
        @SerializedName("active")
        private boolean active;

        public String getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public boolean isActive() { return active; }
        public void setName(String name) { this.name = name; }
        public void setDescription(String description) { this.description = description; }
        public void setActive(boolean active) { this.active = active; }
    }

    public static class FirewallIpRule {
        @SerializedName("id")
        private String id;
        @SerializedName("ip")
        private String ip;
        @SerializedName("hostname")
        private String hostname;
        @SerializedName("action")
        private String action;
        @SerializedName("notes")
        private String notes;

        public String getId() { return id; }
        public String getIp() { return ip; }
        public String getHostname() { return hostname; }
        public String getAction() { return action; }
        public String getNotes() { return notes; }
    }

    public static class RedirectRule {
        private String source;
        private String destination;
        private boolean permanent;

        public RedirectRule(String source, String destination, boolean permanent) {
            this.source = source;
            this.destination = destination;
            this.permanent = permanent;
        }

        public String getSource() { return source; }
        public String getDestination() { return destination; }
        public boolean isPermanent() { return permanent; }
    }

    public static class RoutingRule {
        private String type; // Rewrite, Header, Redirect
        private String source;
        private String destinationOrValue;

        public RoutingRule(String type, String source, String destinationOrValue) {
            this.type = type;
            this.source = source;
            this.destinationOrValue = destinationOrValue;
        }

        public String getType() { return type; }
        public String getSource() { return source; }
        public String getDestinationOrValue() { return destinationOrValue; }
    }

    public static class ActivityEvent {
        @SerializedName("id")
        private String id;
        @SerializedName("type")
        private String type;
        @SerializedName("createdAt")
        private long createdAt;
        @SerializedName("text")
        private String text;
        @SerializedName("principal")
        private Principal principal;
        @SerializedName("payload")
        private Map<String, Object> payload;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public Principal getPrincipal() { return principal; }
        public void setPrincipal(Principal principal) { this.principal = principal; }
    }

    public static class Principal {
        @SerializedName("username")
        private String username;
        @SerializedName("name")
        private String name;

        public String getUsername() { return username; }
        public String getName() { return name; }
        public void setUsername(String username) { this.username = username; }
    }

    public static class EventsResponse {
        @SerializedName("events")
        private List<ActivityEvent> events;
        public List<ActivityEvent> getEvents() { return events; }
        public void setEvents(List<ActivityEvent> events) { this.events = events; }
    }
}
