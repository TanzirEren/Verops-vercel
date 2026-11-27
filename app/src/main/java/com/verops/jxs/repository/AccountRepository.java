package com.verops.jxs.repository;

import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.api.VercelApiService;
import com.verops.jxs.data.AccountStorage;
import com.verops.jxs.data.NotificationStorage;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.model.VercelTeam;
import com.verops.jxs.model.VercelUser;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import retrofit2.Response;

public class AccountRepository {
    private final AccountStorage accountStorage;
    private final SettingsStorage settingsStorage;
    private final NotificationStorage notificationStorage;
    private final ApiClientFactory apiFactory;
    private final String vercelBaseUrl;

    public AccountRepository(AccountStorage accountStorage, SettingsStorage settingsStorage,
                             NotificationStorage notificationStorage, ApiClientFactory apiFactory) {
        this(accountStorage, settingsStorage, notificationStorage, apiFactory, ApiClientFactory.VERCEL_BASE_URL);
    }

    public AccountRepository(AccountStorage accountStorage, SettingsStorage settingsStorage,
                             NotificationStorage notificationStorage, ApiClientFactory apiFactory,
                             String vercelBaseUrl) {
        this.accountStorage = accountStorage;
        this.settingsStorage = settingsStorage;
        this.notificationStorage = notificationStorage;
        this.apiFactory = apiFactory;
        this.vercelBaseUrl = vercelBaseUrl;
    }

    public ApiResult<VercelAccount> validateAndSaveAccount(String label, String rawToken) {
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return ApiResult.error("Please enter a Vercel Personal Access Token.");
        }
        String trimmedToken = rawToken.trim();
        String accountLabel = (label == null || label.trim().isEmpty()) ? "Vercel Account" : label.trim();

        try {
            VercelApiService adHoc = apiFactory.createAdHocVercelClientWithToken(trimmedToken, vercelBaseUrl);
            Response<VercelUser.UserResponse> res = adHoc.getUser().execute();
            if (!res.isSuccessful() || res.body() == null || res.body().getUser() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/account/tokens");
            }
            VercelUser user = res.body().getUser();
            String id = "acc_" + (user.getId() != null ? user.getId() : UUID.randomUUID().toString());
            VercelAccount account = new VercelAccount(
                    id,
                    accountLabel,
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getName()
            );
            accountStorage.saveAccount(account, trimmedToken);
            accountStorage.setActiveAccountId(account.getId());
            settingsStorage.setDemoMode(false);
            settingsStorage.setOnboardingDone(true);
            notificationStorage.add("Account Connected",
                    "Connected " + accountLabel + " (@" + user.getUsername() + ") using Keystore encryption.", "SUCCESS");
            return ApiResult.success(account);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/account/tokens");
        }
    }

    public ApiResult<VercelUser> verifyActiveConnection() {
        if (settingsStorage.isDemoMode()) {
            VercelUser u = new VercelUser();
            u.setId("usr_demo_01");
            u.setUsername("tenix-demo");
            u.setEmail("ops@tenix.dev");
            u.setName("TENIx Demo Engineer");
            return ApiResult.success(u);
        }
        VercelAccount active = accountStorage.getActiveAccount();
        if (active == null) {
            return ApiResult.error("No Vercel account connected.");
        }
        try {
            Response<VercelUser.UserResponse> res = apiFactory.vercel().getUser().execute();
            if (!res.isSuccessful() || res.body() == null || res.body().getUser() == null) {
                active.setConnectionStatus("DISCONNECTED");
                accountStorage.updateAccountMetadata(active);
                return ApiErrorParser.fromResponse(res, "https://vercel.com/account/tokens");
            }
            active.setConnectionStatus("CONNECTED");
            active.setLastVerifiedAt(System.currentTimeMillis());
            accountStorage.updateAccountMetadata(active);
            return ApiResult.success(res.body().getUser());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/account/tokens");
        }
    }

    public ApiResult<List<VercelTeam>> fetchTeams() {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoTeams());
        }
        if (accountStorage.getActiveAccount() == null) {
            return ApiResult.success(Collections.emptyList());
        }
        try {
            List<VercelTeam> all = new ArrayList<>();
            Long until = null;
            int pages = 0;
            do {
                Response<VercelTeam.TeamsResponse> res = apiFactory.vercel().getTeams(50, until).execute();
                if (!res.isSuccessful() || res.body() == null) {
                    return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
                }
                if (res.body().getTeams() != null) {
                    all.addAll(res.body().getTeams());
                }
                until = res.body().getPagination() != null ? res.body().getPagination().getNext() : null;
                pages++;
            } while (until != null && pages < 10);
            return ApiResult.success(all);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public List<VercelAccount> getSavedAccounts() {
        if (settingsStorage.isDemoMode() && accountStorage.getAccounts().isEmpty()) {
            return Collections.singletonList(DemoDataProvider.createDemoAccount());
        }
        return accountStorage.getAccounts();
    }

    public VercelAccount getActiveAccount() {
        if (settingsStorage.isDemoMode()) {
            VercelAccount real = accountStorage.getActiveAccount();
            return real != null ? real : DemoDataProvider.createDemoAccount();
        }
        return accountStorage.getActiveAccount();
    }

    public String getActiveTeamId() {
        VercelAccount acc = getActiveAccount();
        if (acc == null) return null;
        String tid = acc.getActiveTeamId();
        return (tid != null && !tid.isEmpty()) ? tid : null;
    }

    public void switchActiveAccount(String accountId) {
        accountStorage.setActiveAccountId(accountId);
        settingsStorage.setDemoMode(false);
    }

    public void switchActiveTeam(String teamId, String teamName) {
        VercelAccount acc = accountStorage.getActiveAccount();
        if (acc == null || acc.isDemo()) return;
        acc.setActiveTeamId(teamId);
        acc.setActiveTeamName(teamName);
        accountStorage.updateAccountMetadata(acc);
    }

    public void removeAccount(String accountId) {
        accountStorage.removeAccount(accountId);
        notificationStorage.add("Account Removed", "Removed saved Vercel credentials from Keystore.", "INFO");
    }

    public boolean hasAnyConnectedAccount() {
        return !accountStorage.getAccounts().isEmpty() || settingsStorage.isDemoMode();
    }
}
