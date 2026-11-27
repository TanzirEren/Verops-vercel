package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class GitModels {
    public static class GitRepoItem {
        @SerializedName("id")
        private long id;
        @SerializedName("name")
        private String name;
        @SerializedName("slug")
        private String slug;
        @SerializedName("full_name")
        private String fullName;
        @SerializedName("defaultBranch")
        private String defaultBranch;
        @SerializedName("default_branch")
        private String githubDefaultBranch;
        @SerializedName("private")
        private boolean isPrivate;
        @SerializedName("namespace")
        private String namespace;
        @SerializedName("owner")
        private RepoOwner owner;
        @SerializedName("provider")
        private String provider;

        public long getId() { return id; }
        public void setId(long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSlug() { return slug; }
        public void setSlug(String slug) { this.slug = slug; }
        public String getDisplayFullName() {
            if (slug != null && !slug.isEmpty()) return slug;
            if (fullName != null && !fullName.isEmpty()) return fullName;
            if (namespace != null && name != null) return namespace + "/" + name;
            return name != null ? name : "";
        }
        public String getOrg() {
            String full = getDisplayFullName();
            int slash = full.indexOf('/');
            if (slash > 0) return full.substring(0, slash);
            if (owner != null && owner.getLogin() != null) return owner.getLogin();
            return namespace != null ? namespace : "";
        }
        public String getRepoName() {
            String full = getDisplayFullName();
            int slash = full.indexOf('/');
            return slash > 0 ? full.substring(slash + 1) : (name != null ? name : full);
        }
        public String getDefaultBranch() {
            if (defaultBranch != null && !defaultBranch.isEmpty()) return defaultBranch;
            if (githubDefaultBranch != null && !githubDefaultBranch.isEmpty()) return githubDefaultBranch;
            return "main";
        }
        public void setDefaultBranch(String defaultBranch) { this.defaultBranch = defaultBranch; }
        public boolean isPrivate() { return isPrivate; }
        public void setPrivate(boolean aPrivate) { isPrivate = aPrivate; }
    }

    public static class RepoOwner {
        @SerializedName("login")
        private String login;
        public String getLogin() { return login; }
    }

    public static class GitReposResponse {
        @SerializedName("repos")
        private List<GitRepoItem> repos;
        public List<GitRepoItem> getRepos() { return repos; }
        public void setRepos(List<GitRepoItem> repos) { this.repos = repos; }
    }

    public static class GitBranchItem {
        @SerializedName("name")
        private String name;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
