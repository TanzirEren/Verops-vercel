package com.verops.jxs.repository;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.EdgeConfigModels;
import com.verops.jxs.model.InfraModels;
import java.util.Collections;
import java.util.List;
import retrofit2.Response;

public class InfraToolsRepository {
    private final ApiClientFactory apiFactory;
    private final AccountRepository accountRepo;
    private final SettingsStorage settingsStorage;

    public InfraToolsRepository(ApiClientFactory apiFactory, AccountRepository accountRepo, SettingsStorage settingsStorage) {
        this.apiFactory = apiFactory;
        this.accountRepo = accountRepo;
        this.settingsStorage = settingsStorage;
    }

    public ApiResult<List<EdgeConfigModels.EdgeConfigStore>> fetchEdgeConfigs() {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoEdgeConfigs());
        }
        try {
            Response<List<EdgeConfigModels.EdgeConfigStore>> res = apiFactory.vercel()
                    .getEdgeConfigs(accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/stores");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/stores");
        }
    }

    public ApiResult<EdgeConfigModels.EdgeConfigStore> createEdgeConfig(String slug) {
        if (settingsStorage.isDemoMode()) {
            EdgeConfigModels.EdgeConfigStore s = new EdgeConfigModels.EdgeConfigStore();
            s.setId("ecfg_" + System.currentTimeMillis());
            s.setSlug(slug);
            return ApiResult.success(s);
        }
        try {
            Response<EdgeConfigModels.EdgeConfigStore> res = apiFactory.vercel()
                    .createEdgeConfig(accountRepo.getActiveTeamId(), new EdgeConfigModels.CreateEdgeConfigRequest(slug)).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/stores");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/stores");
        }
    }

    public ApiResult<List<EdgeConfigModels.EdgeConfigItem>> fetchEdgeConfigItems(String edgeConfigId) {
        if (settingsStorage.isDemoMode()) {
            EdgeConfigModels.EdgeConfigItem item = new EdgeConfigModels.EdgeConfigItem();
            item.setKey("maintenance_mode");
            item.setValue(new JsonPrimitive(false));
            return ApiResult.success(Collections.singletonList(item));
        }
        try {
            Response<List<EdgeConfigModels.EdgeConfigItem>> res = apiFactory.vercel()
                    .getEdgeConfigItems(edgeConfigId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/stores");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/stores");
        }
    }

    public ApiResult<Void> upsertEdgeConfigItem(String edgeConfigId, String key, String value) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<JsonElement> res = apiFactory.vercel().patchEdgeConfigItems(
                    edgeConfigId,
                    accountRepo.getActiveTeamId(),
                    new EdgeConfigModels.EdgeConfigPatchRequest(
                            new EdgeConfigModels.EdgeConfigPatchOperation("upsert", key, value)
                    )
            ).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/stores");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/stores");
        }
    }

    public ApiResult<List<InfraModels.WebhookItem>> fetchWebhooks(String projectId) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoWebhooks());
        }
        try {
            Response<List<InfraModels.WebhookItem>> res = apiFactory.vercel()
                    .getWebhooks(accountRepo.getActiveTeamId(), projectId).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/settings/webhooks");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/settings/webhooks");
        }
    }

    public ApiResult<InfraModels.WebhookItem> createWebhook(String url, List<String> events, List<String> projectIds) {
        if (settingsStorage.isDemoMode()) {
            InfraModels.WebhookItem w = new InfraModels.WebhookItem();
            w.setId("wh_" + System.currentTimeMillis());
            w.setUrl(url);
            w.setEvents(events);
            return ApiResult.success(w);
        }
        try {
            Response<InfraModels.WebhookItem> res = apiFactory.vercel()
                    .createWebhook(accountRepo.getActiveTeamId(),
                            new InfraModels.CreateWebhookRequest(url, events, projectIds)).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/settings/webhooks");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/settings/webhooks");
        }
    }

    public ApiResult<Void> deleteWebhook(String webhookId) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<Void> res = apiFactory.vercel()
                    .deleteWebhook(webhookId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/settings/webhooks");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/settings/webhooks");
        }
    }

    public ApiResult<InfraModels.FirewallConfig> fetchFirewallConfig(String projectId) {
        if (settingsStorage.isDemoMode()) {
            InfraModels.FirewallConfig cfg = new InfraModels.FirewallConfig();
            cfg.setFirewallEnabled(true);
            cfg.setAttackModeEnabled(false);
            cfg.setVersion("active");
            return ApiResult.success(cfg);
        }
        try {
            Response<InfraModels.FirewallConfig> res = apiFactory.vercel()
                    .getFirewallConfig("active", projectId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<InfraModels.FirewallConfig> updateFirewallConfig(String projectId, InfraModels.FirewallConfig config) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(config);
        try {
            Response<InfraModels.FirewallConfig> res = apiFactory.vercel()
                    .updateFirewallConfig(projectId, accountRepo.getActiveTeamId(), config).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }
}
