package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class VercelDeployment {
    @SerializedName(value = "uid", alternate = {"id"})
    private String uid;
    @SerializedName("name")
    private String name;
    @SerializedName("projectId")
    private String projectId;
    @SerializedName("url")
    private String url;
    @SerializedName(value = "readyState", alternate = {"state"})
    private String readyState;
    @SerializedName("target")
    private String target;
    @SerializedName("createdAt")
    private long createdAt;
    @SerializedName("buildingAt")
    private long buildingAt;
    @SerializedName("ready")
    private long readyAt;
    @SerializedName("alias")
    private List<String> alias;
    @SerializedName("regions")
    private List<String> regions;
    @SerializedName("inspectorUrl")
    private String inspectorUrl;
    @SerializedName("meta")
    private Map<String, String> meta;
    @SerializedName("creator")
    private Creator creator;
    @SerializedName("errorCode")
    private String errorCode;
    @SerializedName("errorMessage")
    private String errorMessage;

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getReadyState() { return readyState != null ? readyState : "QUEUED"; }
    public void setReadyState(String readyState) { this.readyState = readyState; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getBuildingAt() { return buildingAt; }
    public void setBuildingAt(long buildingAt) { this.buildingAt = buildingAt; }
    public long getReadyAt() { return readyAt; }
    public void setReadyAt(long readyAt) { this.readyAt = readyAt; }
    public List<String> getAlias() { return alias; }
    public void setAlias(List<String> alias) { this.alias = alias; }
    public List<String> getRegions() { return regions; }
    public void setRegions(List<String> regions) { this.regions = regions; }
    public String getInspectorUrl() { return inspectorUrl; }
    public void setInspectorUrl(String inspectorUrl) { this.inspectorUrl = inspectorUrl; }
    public Map<String, String> getMeta() { return meta; }
    public void setMeta(Map<String, String> meta) { this.meta = meta; }
    public Creator getCreator() { return creator; }
    public void setCreator(Creator creator) { this.creator = creator; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getHttpsUrl() {
        if (url == null || url.isEmpty()) return "";
        return url.startsWith("http") ? url : "https://" + url;
    }

    public String getGitBranch() {
        if (meta == null) return null;
        if (meta.containsKey("githubCommitRef")) return meta.get("githubCommitRef");
        if (meta.containsKey("gitlabCommitRef")) return meta.get("gitlabCommitRef");
        if (meta.containsKey("bitbucketCommitRef")) return meta.get("bitbucketCommitRef");
        return null;
    }

    public String getCommitMessage() {
        if (meta == null) return null;
        if (meta.containsKey("githubCommitMessage")) return meta.get("githubCommitMessage");
        if (meta.containsKey("gitlabCommitMessage")) return meta.get("gitlabCommitMessage");
        if (meta.containsKey("bitbucketCommitMessage")) return meta.get("bitbucketCommitMessage");
        return null;
    }

    public String getCommitSha() {
        if (meta == null) return null;
        if (meta.containsKey("githubCommitSha")) return meta.get("githubCommitSha");
        if (meta.containsKey("gitlabCommitSha")) return meta.get("gitlabCommitSha");
        return null;
    }

    public boolean isTerminalState() {
        String state = getReadyState();
        return "READY".equalsIgnoreCase(state) || "ERROR".equalsIgnoreCase(state) || "CANCELED".equalsIgnoreCase(state);
    }

    public static class Creator {
        @SerializedName("uid")
        private String uid;
        @SerializedName("username")
        private String username;
        @SerializedName("email")
        private String email;

        public String getUid() { return uid; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public void setUsername(String username) { this.username = username; }
    }

    public static class DeploymentsResponse {
        @SerializedName("deployments")
        private List<VercelDeployment> deployments;
        @SerializedName("pagination")
        private PaginationInfo pagination;

        public List<VercelDeployment> getDeployments() { return deployments; }
        public void setDeployments(List<VercelDeployment> deployments) { this.deployments = deployments; }
        public PaginationInfo getPagination() { return pagination; }
        public void setPagination(PaginationInfo pagination) { this.pagination = pagination; }
    }

    public static class DeploymentFileSpec {
        @SerializedName("file")
        private String file;
        @SerializedName("sha")
        private String sha;
        @SerializedName("size")
        private long size;

        public DeploymentFileSpec(String file, String sha, long size) {
            this.file = file;
            this.sha = sha;
            this.size = size;
        }

        public String getFile() { return file; }
        public String getSha() { return sha; }
        public long getSize() { return size; }
    }

    public static class GitSource {
        @SerializedName("type")
        private String type;
        @SerializedName("repoId")
        private Long repoId;
        @SerializedName("org")
        private String org;
        @SerializedName("repo")
        private String repo;
        @SerializedName("ref")
        private String ref;

        public GitSource(String type, Long repoId, String org, String repo, String ref) {
            this.type = type;
            this.repoId = repoId;
            this.org = org;
            this.repo = repo;
            this.ref = ref;
        }
    }

    public static class ProjectSettingsSpec {
        @SerializedName("framework")
        private String framework;
        @SerializedName("buildCommand")
        private String buildCommand;
        @SerializedName("outputDirectory")
        private String outputDirectory;
        @SerializedName("installCommand")
        private String installCommand;
        @SerializedName("rootDirectory")
        private String rootDirectory;

        public void setFramework(String framework) { this.framework = framework; }
        public void setBuildCommand(String buildCommand) { this.buildCommand = buildCommand; }
        public void setOutputDirectory(String outputDirectory) { this.outputDirectory = outputDirectory; }
        public void setInstallCommand(String installCommand) { this.installCommand = installCommand; }
        public void setRootDirectory(String rootDirectory) { this.rootDirectory = rootDirectory; }
    }

    public static class CreateDeploymentRequest {
        @SerializedName("name")
        private String name;
        @SerializedName("project")
        private String project;
        @SerializedName("target")
        private String target;
        @SerializedName("deploymentId")
        private String deploymentId;
        @SerializedName("withLatestCommit")
        private Boolean withLatestCommit;
        @SerializedName("files")
        private List<DeploymentFileSpec> files;
        @SerializedName("gitSource")
        private GitSource gitSource;
        @SerializedName("projectSettings")
        private ProjectSettingsSpec projectSettings;

        public String getTarget() { return target; }
        public void setName(String name) { this.name = name; }
        public void setProject(String project) { this.project = project; }
        public void setTarget(String target) { this.target = target; }
        public void setDeploymentId(String deploymentId) { this.deploymentId = deploymentId; }
        public void setWithLatestCommit(Boolean withLatestCommit) { this.withLatestCommit = withLatestCommit; }
        public void setFiles(List<DeploymentFileSpec> files) { this.files = files; }
        public void setGitSource(GitSource gitSource) { this.gitSource = gitSource; }
        public void setProjectSettings(ProjectSettingsSpec projectSettings) { this.projectSettings = projectSettings; }
    }
}
