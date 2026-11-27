package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;

public class DeploymentEvent {
    @SerializedName("type")
    private String type;
    @SerializedName("created")
    private long created;
    @SerializedName("text")
    private String text;
    @SerializedName("payload")
    private Payload payload;

    public String getType() { return type != null ? type : "stdout"; }
    public void setType(String type) { this.type = type; }
    public long getCreated() { return created; }
    public void setCreated(long created) { this.created = created; }
    public String getText() {
        if (text != null && !text.isEmpty()) return text;
        if (payload != null && payload.getText() != null) return payload.getText();
        return "";
    }
    public void setText(String text) { this.text = text; }
    public Payload getPayload() { return payload; }
    public void setPayload(Payload payload) { this.payload = payload; }

    public boolean isErrorEvent() {
        String t = getType().toLowerCase();
        String msg = getText().toLowerCase();
        return t.contains("stderr") || t.contains("error") || msg.contains("error:") || msg.contains("failed");
    }

    public static class Payload {
        @SerializedName("text")
        private String text;
        @SerializedName("statusCode")
        private Integer statusCode;

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public Integer getStatusCode() { return statusCode; }
        public void setStatusCode(Integer statusCode) { this.statusCode = statusCode; }
    }
}
