package com.verops.jxs.repository;

import com.google.gson.JsonElement;
import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.EnvVariable;
import java.util.Collections;
import java.util.List;
import retrofit2.Response;

public class EnvVarRepository {
    private final ApiClientFactory apiFactory;
    private final AccountRepository accountRepo;
    private final SettingsStorage settingsStorage;

    public EnvVarRepository(ApiClientFactory apiFactory, AccountRepository accountRepo, SettingsStorage settingsStorage) {
        this.apiFactory = apiFactory;
        this.accountRepo = accountRepo;
        this.settingsStorage = settingsStorage;
    }

    public ApiResult<List<EnvVariable>> fetchEnvVars(String projectIdOrName) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoEnvVars());
        }
        try {
            Response<EnvVariable.EnvVarsResponse> res = apiFactory.vercel()
                    .getEnvVars(projectIdOrName, accountRepo.getActiveTeamId(), "true").execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            List<EnvVariable> envs = res.body().getEnvs();
            return ApiResult.success(envs != null ? envs : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<Void> createOrUpsertEnvVar(String projectIdOrName, EnvVariable.UpsertEnvRequest req) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(null);
        }
        try {
            Response<JsonElement> res = apiFactory.vercel()
                    .createEnvVar(projectIdOrName, accountRepo.getActiveTeamId(), Boolean.TRUE, req).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<EnvVariable> updateEnvVar(String projectIdOrName, String envId, EnvVariable.UpsertEnvRequest req) {
        if (settingsStorage.isDemoMode()) {
            EnvVariable ev = new EnvVariable();
            ev.setId(envId);
            ev.setKey(req.getKey());
            ev.setType(req.getType());
            ev.setTarget(req.getTarget());
            return ApiResult.success(ev);
        }
        try {
            Response<EnvVariable> res = apiFactory.vercel()
                    .updateEnvVar(projectIdOrName, envId, accountRepo.getActiveTeamId(), req).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<Void> deleteEnvVar(String projectIdOrName, String envId) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(null);
        }
        try {
            Response<Void> res = apiFactory.vercel()
                    .deleteEnvVar(projectIdOrName, envId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }
}
