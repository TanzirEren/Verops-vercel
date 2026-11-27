package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ProjectDomain {
    @SerializedName("name")
    private String name;
    @SerializedName("apexName")
    private String apexName;
    @SerializedName("projectId")
    private String projectId;
    @SerializedName("verified")
    private boolean verified;
    @SerializedName("redirect")
    private String redirect;
    @SerializedName("redirectStatusCode")
    private Integer redirectStatusCode;
    @SerializedName("gitBranch")
    private String gitBranch;
    @SerializedName("verification")
    private List<VerificationRecord> verification;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getApexName() { return apexName; }
    public void setApexName(String apexName) { this.apexName = apexName; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public String getRedirect() { return redirect; }
    public void setRedirect(String redirect) { this.redirect = redirect; }
    public Integer getRedirectStatusCode() { return redirectStatusCode; }
    public void setRedirectStatusCode(Integer redirectStatusCode) { this.redirectStatusCode = redirectStatusCode; }
    public String getGitBranch() { return gitBranch; }
    public void setGitBranch(String gitBranch) { this.gitBranch = gitBranch; }
    public List<VerificationRecord> getVerification() { return verification; }
    public void setVerification(List<VerificationRecord> verification) { this.verification = verification; }

    public static class VerificationRecord {
        @SerializedName("type")
        private String type;
        @SerializedName("domain")
        private String domain;
        @SerializedName("value")
        private String value;
        @SerializedName("reason")
        private String reason;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDomain() { return domain; }
        public void setDomain(String domain) { this.domain = domain; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class DomainsResponse {
        @SerializedName("domains")
        private List<ProjectDomain> domains;
        @SerializedName("pagination")
        private PaginationInfo pagination;
        public List<ProjectDomain> getDomains() { return domains; }
        public void setDomains(List<ProjectDomain> domains) { this.domains = domains; }
    }

    public static class DomainConfig {
        @SerializedName("configuredBy")
        private String configuredBy;
        @SerializedName("misconfigured")
        private boolean misconfigured;
        @SerializedName("acceptedChallenges")
        private List<String> acceptedChallenges;
        @SerializedName("recommendedIPv4")
        private List<RecommendedValue> recommendedIPv4;
        @SerializedName("recommendedCNAME")
        private List<RecommendedValue> recommendedCNAME;

        public String getConfiguredBy() { return configuredBy; }
        public void setConfiguredBy(String configuredBy) { this.configuredBy = configuredBy; }
        public boolean isMisconfigured() { return misconfigured; }
        public void setMisconfigured(boolean misconfigured) { this.misconfigured = misconfigured; }
        public List<String> getAcceptedChallenges() { return acceptedChallenges; }
        public List<RecommendedValue> getRecommendedIPv4() { return recommendedIPv4; }
        public List<RecommendedValue> getRecommendedCNAME() { return recommendedCNAME; }
    }

    public static class RecommendedValue {
        @SerializedName("rank")
        private int rank;
        @SerializedName("value")
        private List<String> value;
        public int getRank() { return rank; }
        public List<String> getValue() { return value; }
    }

    public static class DnsRecord {
        @SerializedName("id")
        private String id;
        @SerializedName("name")
        private String name;
        @SerializedName("type")
        private String type;
        @SerializedName("value")
        private String value;
        @SerializedName("ttl")
        private Integer ttl;
        @SerializedName("mxPriority")
        private Integer mxPriority;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
        public Integer getTtl() { return ttl; }
        public void setTtl(Integer ttl) { this.ttl = ttl; }
        public Integer getMxPriority() { return mxPriority; }
        public void setMxPriority(Integer mxPriority) { this.mxPriority = mxPriority; }
    }

    public static class DnsRecordsResponse {
        @SerializedName("records")
        private List<DnsRecord> records;
        @SerializedName("pagination")
        private PaginationInfo pagination;
        public List<DnsRecord> getRecords() { return records; }
        public void setRecords(List<DnsRecord> records) { this.records = records; }
    }

    public static class AddDomainRequest {
        @SerializedName("name")
        private String name;
        @SerializedName("gitBranch")
        private String gitBranch;
        @SerializedName("redirect")
        private String redirect;

        public AddDomainRequest(String name, String gitBranch, String redirect) {
            this.name = name;
            this.gitBranch = gitBranch;
            this.redirect = redirect;
        }
    }

    public static class CreateDnsRecordRequest {
        @SerializedName("name")
        private String name;
        @SerializedName("type")
        private String type;
        @SerializedName("value")
        private String value;
        @SerializedName("ttl")
        private Integer ttl;
        @SerializedName("mxPriority")
        private Integer mxPriority;

        public CreateDnsRecordRequest(String name, String type, String value, Integer ttl, Integer mxPriority) {
            this.name = name;
            this.type = type;
            this.value = value;
            this.ttl = ttl;
            this.mxPriority = mxPriority;
        }
    }
}
