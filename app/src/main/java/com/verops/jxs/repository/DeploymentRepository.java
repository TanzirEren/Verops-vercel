package com.verops.jxs.repository;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.NotificationStorage;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.RuntimeLogEntry;
import com.verops.jxs.model.VercelDeployment;
import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;

public class DeploymentRepository {
    public interface UploadProgressListener {
        void onProgress(int uploaded, int total, String currentFile);
    }

    private final ApiClientFactory apiFactory;
    private final AccountRepository accountRepo;
    private final EnvVarRepository envVarRepo;
    private final SettingsStorage settingsStorage;
    private final NotificationStorage notificationStorage;
    private final Gson gson = new Gson();

    public DeploymentRepository(ApiClientFactory apiFactory, AccountRepository accountRepo,
                                EnvVarRepository envVarRepo, SettingsStorage settingsStorage,
                                NotificationStorage notificationStorage) {
        this.apiFactory = apiFactory;
        this.accountRepo = accountRepo;
        this.envVarRepo = envVarRepo;
        this.settingsStorage = settingsStorage;
        this.notificationStorage = notificationStorage;
    }

    public ApiResult<List<VercelDeployment>> fetchDeployments(String projectId, String state, String target, boolean fetchAllPages) {
        if (settingsStorage.isDemoMode()) {
            List<VercelDeployment> all = DemoDataProvider.getDemoDeployments();
            List<VercelDeployment> filtered = new ArrayList<>();
            for (VercelDeployment d : all) {
                if (projectId != null && !projectId.isEmpty() && !projectId.equals(d.getProjectId())) continue;
                if (state != null && !state.isEmpty() && !state.equalsIgnoreCase(d.getReadyState())) continue;
                if (target != null && !target.isEmpty() && !target.equalsIgnoreCase(d.getTarget())) continue;
                filtered.add(d);
            }
            return ApiResult.success(filtered);
        }

        String teamId = accountRepo.getActiveTeamId();
        try {
            List<VercelDeployment> all = new ArrayList<>();
            Long until = null;
            int pages = 0;
            do {
                Response<VercelDeployment.DeploymentsResponse> res = apiFactory.vercel().getDeployments(
                        teamId,
                        (projectId != null && !projectId.isEmpty()) ? projectId : null,
                        30,
                        until,
                        (state != null && !state.isEmpty()) ? state : null,
                        (target != null && !target.isEmpty()) ? target : null
                ).execute();
                if (!res.isSuccessful() || res.body() == null) {
                    return ApiErrorParser.fromResponse(res, "https://vercel.com/deployments");
                }
                if (res.body().getDeployments() != null) {
                    all.addAll(res.body().getDeployments());
                }
                until = res.body().getPagination() != null ? res.body().getPagination().getNext() : null;
                pages++;
            } while (fetchAllPages && until != null && pages < 5);
            return ApiResult.success(all);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/deployments");
        }
    }

    public ApiResult<VercelDeployment> fetchDeploymentDetail(String idOrUrl) {
        if (settingsStorage.isDemoMode()) {
            for (VercelDeployment d : DemoDataProvider.getDemoDeployments()) {
                if (d.getUid().equals(idOrUrl)) return ApiResult.success(d);
            }
            return ApiResult.success(DemoDataProvider.getDemoDeployments().get(0));
        }
        try {
            Response<VercelDeployment> res = apiFactory.vercel().getDeployment(idOrUrl, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/deployments");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/deployments");
        }
    }

    public ApiResult<VercelDeployment> createGitDeployment(String projectName, String org, String repo,
                                                           Long repoId, String branch, AppModels.PreflightConfig preflight) {
        if (settingsStorage.isDemoMode()) {
            VercelDeployment d = DemoDataProvider.getDemoDeployments().get(0);
            d.setName(projectName);
            notificationStorage.add("Demo Deployment Triggered", "Simulated Git deployment for " + projectName, "INFO");
            return ApiResult.success(d);
        }

        if (preflight != null && !preflight.getPendingEnvVars().isEmpty()) {
            for (EnvVariable.UpsertEnvRequest envReq : preflight.getPendingEnvVars()) {
                ApiResult<Void> envRes = envVarRepo.createOrUpsertEnvVar(projectName, envReq);
                if (!envRes.isSuccess()) {
                    return ApiResult.error("Preflight env var '" + envReq.getKey() + "' failed: " + envRes.getErrorMessage(),
                            envRes.getErrorCode(), envRes.getHttpStatus(), envRes.isPermissionOrPlanRestricted(), envRes.getDashboardFallbackUrl());
                }
            }
        }

        VercelDeployment.CreateDeploymentRequest req = new VercelDeployment.CreateDeploymentRequest();
        req.setName(projectName);
        req.setProject(projectName);
        req.setTarget(preflight != null ? preflight.getTarget() : "production");
        req.setGitSource(new VercelDeployment.GitSource("github", repoId, org, repo, branch));
        req.setProjectSettings(toSettingsSpec(preflight));

        try {
            Response<VercelDeployment> res = apiFactory.vercel()
                    .createDeployment(accountRepo.getActiveTeamId(), "1", req).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/new");
            }
            notificationStorage.add("Git Deployment Started",
                    "Triggered " + req.getTarget() + " build for " + projectName + " (" + branch + ").", "SUCCESS");
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/new");
        }
    }

    public ApiResult<VercelDeployment> deployLocalFiles(String projectName, List<AppModels.LocalProjectFile> files,
                                                        AppModels.PreflightConfig preflight,
                                                        UploadProgressListener progressListener) {
        if (files == null || files.isEmpty()) {
            return ApiResult.error("No files selected for deployment.");
        }
        if (settingsStorage.isDemoMode()) {
            for (int i = 0; i < files.size(); i++) {
                if (progressListener != null) {
                    progressListener.onProgress(i + 1, files.size(), files.get(i).getRelativePath());
                }
            }
            VercelDeployment d = DemoDataProvider.getDemoDeployments().get(0);
            d.setName(projectName);
            return ApiResult.success(d);
        }

        String teamId = accountRepo.getActiveTeamId();
        try {
            if (preflight != null && !preflight.getPendingEnvVars().isEmpty()) {
                for (EnvVariable.UpsertEnvRequest envReq : preflight.getPendingEnvVars()) {
                    ApiResult<Void> envRes = envVarRepo.createOrUpsertEnvVar(projectName, envReq);
                    if (!envRes.isSuccess()) {
                        return ApiResult.error("Preflight env var '" + envReq.getKey() + "' failed: " + envRes.getErrorMessage(),
                                envRes.getErrorCode(), envRes.getHttpStatus(), envRes.isPermissionOrPlanRestricted(), envRes.getDashboardFallbackUrl());
                    }
                }
            }

            List<VercelDeployment.DeploymentFileSpec> fileSpecs = new ArrayList<>(files.size());
            MediaType octet = MediaType.parse("application/octet-stream");
            for (int i = 0; i < files.size(); i++) {
                AppModels.LocalProjectFile f = files.get(i);
                if (progressListener != null) {
                    progressListener.onProgress(i + 1, files.size(), f.getRelativePath());
                }
                RequestBody body = RequestBody.create(f.getBytes(), octet);
                Response<ResponseBody> upRes = apiFactory.vercel()
                        .uploadFile(teamId, f.getSha1(), f.getSize(), body).execute();
                if (!upRes.isSuccessful() && upRes.code() != 409) {
                    return ApiErrorParser.fromResponse(upRes, "https://vercel.com/dashboard");
                }
                fileSpecs.add(new VercelDeployment.DeploymentFileSpec(f.getRelativePath(), f.getSha1(), f.getSize()));
            }

            VercelDeployment.CreateDeploymentRequest deployReq = new VercelDeployment.CreateDeploymentRequest();
            deployReq.setName(projectName);
            deployReq.setProject(projectName);
            deployReq.setTarget(preflight != null ? preflight.getTarget() : "production");
            deployReq.setFiles(fileSpecs);
            deployReq.setProjectSettings(toSettingsSpec(preflight));

            Response<VercelDeployment> createRes = apiFactory.vercel()
                    .createDeployment(teamId, "1", deployReq).execute();
            if (!createRes.isSuccessful() || createRes.body() == null) {
                return ApiErrorParser.fromResponse(createRes, "https://vercel.com/dashboard");
            }
            notificationStorage.add("Mobile Deployment Created",
                    "Uploaded " + files.size() + " files and queued build for " + projectName + ".", "SUCCESS");
            return ApiResult.success(createRes.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    private VercelDeployment.ProjectSettingsSpec toSettingsSpec(AppModels.PreflightConfig p) {
        if (p == null) return null;
        VercelDeployment.ProjectSettingsSpec spec = new VercelDeployment.ProjectSettingsSpec();
        if (nonEmpty(p.getFramework())) spec.setFramework(p.getFramework());
        if (nonEmpty(p.getBuildCommand())) spec.setBuildCommand(p.getBuildCommand());
        if (nonEmpty(p.getOutputDirectory())) spec.setOutputDirectory(p.getOutputDirectory());
        if (nonEmpty(p.getInstallCommand())) spec.setInstallCommand(p.getInstallCommand());
        if (nonEmpty(p.getRootDirectory())) spec.setRootDirectory(p.getRootDirectory());
        return spec;
    }

    private boolean nonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }

    public ApiResult<VercelDeployment> cancelDeployment(String deploymentId) {
        if (settingsStorage.isDemoMode()) {
            VercelDeployment d = DemoDataProvider.getDemoDeployments().get(3);
            d.setReadyState("CANCELED");
            return ApiResult.success(d);
        }
        try {
            Response<VercelDeployment> res = apiFactory.vercel().cancelDeployment(deploymentId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/deployments");
            }
            notificationStorage.add("Deployment Canceled", "Canceled deployment " + deploymentId, "WARNING");
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/deployments");
        }
    }

    public ApiResult<VercelDeployment> redeploy(String projectName, String sourceDeploymentId, String target, boolean withLatestCommit) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoDeployments().get(0));
        }
        VercelDeployment.CreateDeploymentRequest req = new VercelDeployment.CreateDeploymentRequest();
        req.setName(projectName);
        req.setDeploymentId(sourceDeploymentId);
        req.setTarget(target);
        req.setWithLatestCommit(withLatestCommit);
        try {
            Response<VercelDeployment> res = apiFactory.vercel().createDeployment(accountRepo.getActiveTeamId(), "1", req).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/deployments");
            }
            notificationStorage.add("Redeploy Triggered", "Started fresh " + target + " redeploy for " + projectName, "SUCCESS");
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/deployments");
        }
    }

    public ApiResult<Void> promoteDeployment(String projectId, String deploymentId) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<Void> res = apiFactory.vercel().promoteDeployment(projectId, deploymentId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            notificationStorage.add("Promoted to Production", "Deployment " + deploymentId + " promoted.", "SUCCESS");
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<Void> rollbackDeployment(String projectId, String deploymentId) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<Void> res = apiFactory.vercel().rollbackDeployment(projectId, deploymentId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            notificationStorage.add("Production Rolled Back", "Rolled back project to " + deploymentId, "WARNING");
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<List<DeploymentEvent>> fetchBuildLogs(String deploymentId, boolean demoErrorHint) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoEvents(demoErrorHint));
        }
        try {
            Response<ResponseBody> res = apiFactory.vercel().getDeploymentEvents(deploymentId, accountRepo.getActiveTeamId(), 500).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/deployments");
            }
            String raw = res.body().string();
            return ApiResult.success(parseDeploymentEventsPayload(raw));
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/deployments");
        }
    }

    public List<DeploymentEvent> parseDeploymentEventsPayload(String raw) {
        List<DeploymentEvent> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return list;
        String trimmed = raw.trim();
        try {
            if (trimmed.startsWith("[")) {
                JsonElement arr = JsonParser.parseString(trimmed);
                for (JsonElement el : arr.getAsJsonArray()) {
                    DeploymentEvent ev = gson.fromJson(el, DeploymentEvent.class);
                    if (ev != null) list.add(ev);
                }
                return list;
            }
            BufferedReader reader = new BufferedReader(new StringReader(trimmed));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("{")) {
                    DeploymentEvent ev = gson.fromJson(line, DeploymentEvent.class);
                    if (ev != null) list.add(ev);
                }
            }
        } catch (Exception ignored) {}
        return list;
    }

    public ApiResult<List<RuntimeLogEntry>> fetchRuntimeLogs(String projectId, String deploymentId) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoRuntimeLogs());
        }
        try {
            Response<RuntimeLogEntry.RuntimeLogsResponse> res = apiFactory.vercel()
                    .getRuntimeLogs(projectId, deploymentId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/logs");
            }
            List<RuntimeLogEntry> logs = res.body().getLogs();
            return ApiResult.success(logs != null ? logs : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/logs");
        }
    }
}
