package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class VercelProject {
    @SerializedName("id")
    private String id;
    @SerializedName("name")
    private String name;
    @SerializedName("framework")
    private String framework;
    @SerializedName("nodeVersion")
    private String nodeVersion;
    @SerializedName("buildCommand")
    private String buildCommand;
    @SerializedName("outputDirectory")
    private String outputDirectory;
    @SerializedName("installCommand")
    private String installCommand;
    @SerializedName("rootDirectory")
    private String rootDirectory;
    @SerializedName("updatedAt")
    private long updatedAt;
    @SerializedName("createdAt")
    private long createdAt;
    @SerializedName("link")
    private ProjectLink link;
    @SerializedName("latestDeployments")
    private List<VercelDeployment> latestDeployments;
    @SerializedName("targets")
    private Map<String, VercelDeployment> targets;
    @SerializedName("crons")
    private CronMeta crons;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getFramework() { return framework; }
    public void setFramework(String framework) { this.framework = framework; }
    public String getNodeVersion() { return nodeVersion; }
    public void setNodeVersion(String nodeVersion) { this.nodeVersion = nodeVersion; }
    public String getBuildCommand() { return buildCommand; }
    public void setBuildCommand(String buildCommand) { this.buildCommand = buildCommand; }
    public String getOutputDirectory() { return outputDirectory; }
    public void setOutputDirectory(String outputDirectory) { this.outputDirectory = outputDirectory; }
    public String getInstallCommand() { return installCommand; }
    public void setInstallCommand(String installCommand) { this.installCommand = installCommand; }
    public String getRootDirectory() { return rootDirectory; }
    public void setRootDirectory(String rootDirectory) { this.rootDirectory = rootDirectory; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public ProjectLink getLink() { return link; }
    public void setLink(ProjectLink link) { this.link = link; }
    public List<VercelDeployment> getLatestDeployments() { return latestDeployments; }
    public void setLatestDeployments(List<VercelDeployment> latestDeployments) { this.latestDeployments = latestDeployments; }
    public Map<String, VercelDeployment> getTargets() { return targets; }
    public void setTargets(Map<String, VercelDeployment> targets) { this.targets = targets; }
    public CronMeta getCrons() { return crons; }
    public void setCrons(CronMeta crons) { this.crons = crons; }

    public VercelDeployment getPrimaryDeployment() {
        if (targets != null && targets.containsKey("production") && targets.get("production") != null) {
            return targets.get("production");
        }
        if (latestDeployments != null && !latestDeployments.isEmpty()) {
            return latestDeployments.get(0);
        }
        return null;
    }

    public String getProductionUrl() {
        VercelDeployment prod = targets != null ? targets.get("production") : null;
        if (prod != null) {
            if (prod.getAlias() != null && !prod.getAlias().isEmpty()) {
                return "https://" + prod.getAlias().get(0);
            }
            if (prod.getUrl() != null && !prod.getUrl().isEmpty()) {
                return prod.getUrl().startsWith("http") ? prod.getUrl() : "https://" + prod.getUrl();
            }
        }
        VercelDeployment latest = getPrimaryDeployment();
        if (latest != null && latest.getUrl() != null && !latest.getUrl().isEmpty()) {
            return latest.getUrl().startsWith("http") ? latest.getUrl() : "https://" + latest.getUrl();
        }
        return name != null ? "https://" + name + ".vercel.app" : "";
    }

    public static class ProjectLink {
        @SerializedName("type")
        private String type;
        @SerializedName("repo")
        private String repo;
        @SerializedName("org")
        private String org;
        @SerializedName("repoId")
        private Long repoId;
        @SerializedName("productionBranch")
        private String productionBranch;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getRepo() { return repo; }
        public void setRepo(String repo) { this.repo = repo; }
        public String getOrg() { return org; }
        public void setOrg(String org) { this.org = org; }
        public Long getRepoId() { return repoId; }
        public void setRepoId(Long repoId) { this.repoId = repoId; }
        public String getProductionBranch() { return productionBranch; }
        public void setProductionBranch(String productionBranch) { this.productionBranch = productionBranch; }

        public String getDisplayRepo() {
            if (org != null && !org.isEmpty() && repo != null && !repo.contains("/")) {
                return org + "/" + repo;
            }
            return repo != null ? repo : "Unlinked";
        }
    }

    public static class CronMeta {
        @SerializedName("enabledAt")
        private Long enabledAt;
        @SerializedName("definitions")
        private List<CronJobConfig> definitions;

        public Long getEnabledAt() { return enabledAt; }
        public void setEnabledAt(Long enabledAt) { this.enabledAt = enabledAt; }
        public List<CronJobConfig> getDefinitions() { return definitions; }
        public void setDefinitions(List<CronJobConfig> definitions) { this.definitions = definitions; }
    }

    public static class CronJobConfig {
        @SerializedName("path")
        private String path;
        @SerializedName("schedule")
        private String schedule;
        @SerializedName("host")
        private String host;

        public CronJobConfig() {}
        public CronJobConfig(String path, String schedule, String host) {
            this.path = path;
            this.schedule = schedule;
            this.host = host;
        }
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public String getSchedule() { return schedule; }
        public void setSchedule(String schedule) { this.schedule = schedule; }
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
    }

    public static class ProjectsResponse {
        @SerializedName("projects")
        private List<VercelProject> projects;
        @SerializedName("pagination")
        private PaginationInfo pagination;

        public List<VercelProject> getProjects() { return projects; }
        public void setProjects(List<VercelProject> projects) { this.projects = projects; }
        public PaginationInfo getPagination() { return pagination; }
        public void setPagination(PaginationInfo pagination) { this.pagination = pagination; }
    }

    public static class CreateProjectRequest {
        @SerializedName("name")
        private String name;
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
        @SerializedName("gitRepository")
        private GitRepositorySpec gitRepository;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getFramework() { return framework; }
        public void setFramework(String framework) { this.framework = framework; }
        public String getBuildCommand() { return buildCommand; }
        public void setBuildCommand(String buildCommand) { this.buildCommand = buildCommand; }
        public String getOutputDirectory() { return outputDirectory; }
        public void setOutputDirectory(String outputDirectory) { this.outputDirectory = outputDirectory; }
        public String getInstallCommand() { return installCommand; }
        public void setInstallCommand(String installCommand) { this.installCommand = installCommand; }
        public String getRootDirectory() { return rootDirectory; }
        public void setRootDirectory(String rootDirectory) { this.rootDirectory = rootDirectory; }
        public GitRepositorySpec getGitRepository() { return gitRepository; }
        public void setGitRepository(GitRepositorySpec gitRepository) { this.gitRepository = gitRepository; }
    }

    public static class GitRepositorySpec {
        @SerializedName("type")
        private String type;
        @SerializedName("repo")
        private String repo;

        public GitRepositorySpec(String type, String repo) {
            this.type = type;
            this.repo = repo;
        }
        public String getType() { return type; }
        public String getRepo() { return repo; }
    }

    public static class UpdateProjectRequest {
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
        @SerializedName("nodeVersion")
        private String nodeVersion;

        public void setFramework(String framework) { this.framework = framework; }
        public void setBuildCommand(String buildCommand) { this.buildCommand = buildCommand; }
        public void setOutputDirectory(String outputDirectory) { this.outputDirectory = outputDirectory; }
        public void setInstallCommand(String installCommand) { this.installCommand = installCommand; }
        public void setRootDirectory(String rootDirectory) { this.rootDirectory = rootDirectory; }
        public void setNodeVersion(String nodeVersion) { this.nodeVersion = nodeVersion; }
    }
}
