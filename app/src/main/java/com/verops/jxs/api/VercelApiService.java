package com.verops.jxs.api;

import com.google.gson.JsonElement;
import com.verops.jxs.model.EdgeConfigModels;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.GitModels;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.ProjectDomain;
import com.verops.jxs.model.RuntimeLogEntry;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.model.VercelTeam;
import com.verops.jxs.model.VercelUser;
import java.util.List;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface VercelApiService {

    // User & Teams
    @GET("v2/user")
    Call<VercelUser.UserResponse> getUser();

    @GET("v2/teams")
    Call<VercelTeam.TeamsResponse> getTeams(@Query("limit") Integer limit, @Query("until") Long until);

    // Projects
    @GET("v9/projects")
    Call<VercelProject.ProjectsResponse> getProjects(
            @Query("teamId") String teamId,
            @Query("limit") Integer limit,
            @Query("until") Long until,
            @Query("search") String search
    );

    @GET("v9/projects/{idOrName}")
    Call<VercelProject> getProject(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId
    );

    @POST("v10/projects")
    Call<VercelProject> createProject(
            @Query("teamId") String teamId,
            @Body VercelProject.CreateProjectRequest body
    );

    @PATCH("v9/projects/{idOrName}")
    Call<VercelProject> updateProject(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId,
            @Body VercelProject.UpdateProjectRequest body
    );

    @DELETE("v9/projects/{idOrName}")
    Call<Void> deleteProject(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId
    );

    // Environment Variables
    @GET("v9/projects/{idOrName}/env")
    Call<EnvVariable.EnvVarsResponse> getEnvVars(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId,
            @Query("decrypt") String decrypt
    );

    @POST("v10/projects/{idOrName}/env")
    Call<JsonElement> createEnvVar(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId,
            @Query("upsert") Boolean upsert,
            @Body EnvVariable.UpsertEnvRequest body
    );

    @PATCH("v9/projects/{idOrName}/env/{envId}")
    Call<EnvVariable> updateEnvVar(
            @Path("idOrName") String idOrName,
            @Path("envId") String envId,
            @Query("teamId") String teamId,
            @Body EnvVariable.UpsertEnvRequest body
    );

    @DELETE("v9/projects/{idOrName}/env/{envId}")
    Call<Void> deleteEnvVar(
            @Path("idOrName") String idOrName,
            @Path("envId") String envId,
            @Query("teamId") String teamId
    );

    // Deployments & File Uploads
    @GET("v6/deployments")
    Call<VercelDeployment.DeploymentsResponse> getDeployments(
            @Query("teamId") String teamId,
            @Query("projectId") String projectId,
            @Query("limit") Integer limit,
            @Query("until") Long until,
            @Query("state") String state,
            @Query("target") String target
    );

    @GET("v13/deployments/{idOrUrl}")
    Call<VercelDeployment> getDeployment(
            @Path("idOrUrl") String idOrUrl,
            @Query("teamId") String teamId
    );

    @POST("v2/files")
    Call<ResponseBody> uploadFile(
            @Query("teamId") String teamId,
            @Header("x-vercel-digest") String sha1Digest,
            @Header("Content-Length") long contentLength,
            @Body RequestBody fileBytes
    );

    @POST("v13/deployments")
    Call<VercelDeployment> createDeployment(
            @Query("teamId") String teamId,
            @Query("forceNew") String forceNew,
            @Body VercelDeployment.CreateDeploymentRequest body
    );

    @PATCH("v12/deployments/{id}/cancel")
    Call<VercelDeployment> cancelDeployment(
            @Path("id") String deploymentId,
            @Query("teamId") String teamId
    );

    @DELETE("v13/deployments/{id}")
    Call<Void> deleteDeployment(
            @Path("id") String deploymentId,
            @Query("teamId") String teamId
    );

    @POST("v10/projects/{projectId}/promote/{deploymentId}")
    Call<Void> promoteDeployment(
            @Path("projectId") String projectId,
            @Path("deploymentId") String deploymentId,
            @Query("teamId") String teamId
    );

    @POST("v9/projects/{projectId}/rollback/{deploymentId}")
    Call<Void> rollbackDeployment(
            @Path("projectId") String projectId,
            @Path("deploymentId") String deploymentId,
            @Query("teamId") String teamId
    );

    // Build Events & Runtime Logs
    @GET("v3/deployments/{idOrUrl}/events")
    Call<ResponseBody> getDeploymentEvents(
            @Path("idOrUrl") String idOrUrl,
            @Query("teamId") String teamId,
            @Query("limit") Integer limit
    );

    @GET("v1/projects/{projectId}/deployments/{deploymentId}/runtime-logs")
    Call<RuntimeLogEntry.RuntimeLogsResponse> getRuntimeLogs(
            @Path("projectId") String projectId,
            @Path("deploymentId") String deploymentId,
            @Query("teamId") String teamId
    );

    // Domains & DNS
    @GET("v9/projects/{idOrName}/domains")
    Call<ProjectDomain.DomainsResponse> getProjectDomains(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId
    );

    @POST("v10/projects/{idOrName}/domains")
    Call<ProjectDomain> addProjectDomain(
            @Path("idOrName") String idOrName,
            @Query("teamId") String teamId,
            @Body ProjectDomain.AddDomainRequest body
    );

    @POST("v9/projects/{idOrName}/domains/{domain}/verify")
    Call<ProjectDomain> verifyProjectDomain(
            @Path("idOrName") String idOrName,
            @Path("domain") String domain,
            @Query("teamId") String teamId
    );

    @DELETE("v9/projects/{idOrName}/domains/{domain}")
    Call<Void> removeProjectDomain(
            @Path("idOrName") String idOrName,
            @Path("domain") String domain,
            @Query("teamId") String teamId
    );

    @GET("v6/domains/{domain}/config")
    Call<ProjectDomain.DomainConfig> getDomainConfig(
            @Path("domain") String domain,
            @Query("teamId") String teamId
    );

    @GET("v2/domains/{domain}/records")
    Call<ProjectDomain.DnsRecordsResponse> getDnsRecords(
            @Path("domain") String domain,
            @Query("teamId") String teamId,
            @Query("limit") Integer limit
    );

    @POST("v2/domains/{domain}/records")
    Call<ProjectDomain.DnsRecord> createDnsRecord(
            @Path("domain") String domain,
            @Query("teamId") String teamId,
            @Body ProjectDomain.CreateDnsRecordRequest body
    );

    @DELETE("v2/domains/{domain}/records/{recordId}")
    Call<Void> deleteDnsRecord(
            @Path("domain") String domain,
            @Path("recordId") String recordId,
            @Query("teamId") String teamId
    );

    // GitHub / Git Integration Search
    @GET("v1/integrations/search-repo")
    Call<GitModels.GitReposResponse> searchGitRepos(
            @Query("teamId") String teamId,
            @Query("query") String query,
            @Query("provider") String provider
    );

    // Edge Config
    @GET("v1/edge-config")
    Call<List<EdgeConfigModels.EdgeConfigStore>> getEdgeConfigs(@Query("teamId") String teamId);

    @POST("v1/edge-config")
    Call<EdgeConfigModels.EdgeConfigStore> createEdgeConfig(
            @Query("teamId") String teamId,
            @Body EdgeConfigModels.CreateEdgeConfigRequest body
    );

    @GET("v1/edge-config/{id}/items")
    Call<List<EdgeConfigModels.EdgeConfigItem>> getEdgeConfigItems(
            @Path("id") String edgeConfigId,
            @Query("teamId") String teamId
    );

    @PATCH("v1/edge-config/{id}/items")
    Call<JsonElement> patchEdgeConfigItems(
            @Path("id") String edgeConfigId,
            @Query("teamId") String teamId,
            @Body EdgeConfigModels.EdgeConfigPatchRequest body
    );

    // Webhooks
    @GET("v1/webhooks")
    Call<List<InfraModels.WebhookItem>> getWebhooks(
            @Query("teamId") String teamId,
            @Query("projectId") String projectId
    );

    @POST("v1/webhooks")
    Call<InfraModels.WebhookItem> createWebhook(
            @Query("teamId") String teamId,
            @Body InfraModels.CreateWebhookRequest body
    );

    @DELETE("v1/webhooks/{id}")
    Call<Void> deleteWebhook(
            @Path("id") String webhookId,
            @Query("teamId") String teamId
    );

    // Firewall / WAF
    @GET("v1/security/firewall/config/{configVersion}")
    Call<InfraModels.FirewallConfig> getFirewallConfig(
            @Path("configVersion") String configVersion,
            @Query("projectId") String projectId,
            @Query("teamId") String teamId
    );

    @PUT("v1/security/firewall/config")
    Call<InfraModels.FirewallConfig> updateFirewallConfig(
            @Query("projectId") String projectId,
            @Query("teamId") String teamId,
            @Body InfraModels.FirewallConfig body
    );

    // Activity Events
    @GET("v3/events")
    Call<InfraModels.EventsResponse> getActivityEvents(
            @Query("teamId") String teamId,
            @Query("projectIds") String projectIds,
            @Query("limit") Integer limit
    );
}
