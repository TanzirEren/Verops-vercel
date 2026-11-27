package com.verops.jxs.model;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

public class EdgeConfigModels {
    public static class EdgeConfigStore {
        @SerializedName("id")
        private String id;
        @SerializedName("slug")
        private String slug;
        @SerializedName("itemCount")
        private int itemCount;
        @SerializedName("updatedAt")
        private long updatedAt;
        @SerializedName("createdAt")
        private long createdAt;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getSlug() { return slug; }
        public void setSlug(String slug) { this.slug = slug; }
        public int getItemCount() { return itemCount; }
        public void setItemCount(int itemCount) { this.itemCount = itemCount; }
        public long getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class EdgeConfigItem {
        @SerializedName("key")
        private String key;
        @SerializedName("value")
        private JsonElement value;
        @SerializedName("edgeConfigId")
        private String edgeConfigId;
        @SerializedName("updatedAt")
        private long updatedAt;

        public String getKey() { return key; }
        public void setKey(String key) { this.key = key; }
        public JsonElement getValue() { return value; }
        public void setValue(JsonElement value) { this.value = value; }
        public String getValueString() {
            if (value == null || value.isJsonNull()) return "null";
            return value.isJsonPrimitive() ? value.getAsString() : value.toString();
        }
    }

    public static class CreateEdgeConfigRequest {
        @SerializedName("slug")
        private String slug;
        public CreateEdgeConfigRequest(String slug) { this.slug = slug; }
    }

    public static class EdgeConfigPatchOperation {
        @SerializedName("operation")
        private String operation; // upsert or delete
        @SerializedName("key")
        private String key;
        @SerializedName("value")
        private Object value;

        public EdgeConfigPatchOperation(String operation, String key, Object value) {
            this.operation = operation;
            this.key = key;
            this.value = value;
        }
    }

    public static class EdgeConfigPatchRequest {
        @SerializedName("items")
        private List<EdgeConfigPatchOperation> items;

        public EdgeConfigPatchRequest(EdgeConfigPatchOperation op) {
            this.items = Collections.singletonList(op);
        }
    }
}
