package com.verops.jxs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiRequestInspectorBuffer;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.AccountStorage;
import com.verops.jxs.data.KeystoreCryptoManager;
import com.verops.jxs.data.NotificationStorage;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.data.TelegramConfigStorage;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.ProjectDomain;
import com.verops.jxs.model.TelegramModels;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.repository.AccountRepository;
import com.verops.jxs.repository.DeploymentRepository;
import com.verops.jxs.repository.DomainRepository;
import com.verops.jxs.repository.EnvVarRepository;
import com.verops.jxs.repository.ProjectRepository;
import com.verops.jxs.repository.TelegramBotRepository;
import com.verops.jxs.utility.Sha1Utils;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class VeropsApiIntegrationTest {
    private MockWebServer server;
    private AccountStorage accountStorage;
    private SettingsStorage settingsStorage;
    private NotificationStorage notificationStorage;
    private ApiRequestInspectorBuffer inspectorBuffer;
    private ApiClientFactory apiFactory;
    private AccountRepository accountRepo;
    private ProjectRepository projectRepo;
    private EnvVarRepository envVarRepo;
    private DeploymentRepository deploymentRepo;
    private DomainRepository domainRepo;
    private TelegramBotRepository telegramRepo;
    private String baseUrl;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        baseUrl = server.url("/").toString();

        Context ctx = ApplicationProvider.getApplicationContext();
        KeystoreCryptoManager crypto = new KeystoreCryptoManager();
        accountStorage = new AccountStorage(ctx, crypto);
        settingsStorage = new SettingsStorage(ctx);
        settingsStorage.setDemoMode(false);
        notificationStorage = new NotificationStorage(ctx);
        inspectorBuffer = new ApiRequestInspectorBuffer();
        apiFactory = new ApiClientFactory(accountStorage, inspectorBuffer, baseUrl, baseUrl, baseUrl);

        accountRepo = new AccountRepository(accountStorage, settingsStorage, notificationStorage, apiFactory, baseUrl);
        projectRepo = new ProjectRepository(apiFactory, accountRepo, settingsStorage);
        envVarRepo = new EnvVarRepository(apiFactory, accountRepo, settingsStorage);
        deploymentRepo = new DeploymentRepository(apiFactory, accountRepo, envVarRepo, settingsStorage, notificationStorage);
        domainRepo = new DomainRepository(apiFactory, accountRepo, settingsStorage);
        telegramRepo = new TelegramBotRepository(apiFactory, new TelegramConfigStorage(ctx, crypto),
                deploymentRepo, envVarRepo, settingsStorage, notificationStorage, baseUrl);

        // Seed connected account
        accountStorage.saveAccount(new VercelAccount("acc_1", "Primary", "usr_1", "ops", "ops@tenix.dev", "Ops"),
                "vcp_live_test_token_123456");
        accountStorage.setActiveAccountId("acc_1");
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void authenticationValidationAnd401Failure() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"user\":{\"id\":\"usr_99\",\"username\":\"tenix-eng\",\"email\":\"e@tenix.dev\",\"name\":\"TENIx\"}}"));
        ApiResult<VercelAccount> ok = accountRepo.validateAndSaveAccount("Prod", "vcp_valid_pat_9999999999");
        assertTrue(ok.isSuccess());
        assertEquals("tenix-eng", ok.getData().getUsername());
        RecordedRequest req = server.takeRequest();
        assertEquals("Bearer vcp_valid_pat_9999999999", req.getHeader("Authorization"));

        server.enqueue(new MockResponse().setResponseCode(401).setBody(
                "{\"error\":{\"code\":\"forbidden\",\"message\":\"Not authorized\"}}"));
        ApiResult<VercelAccount> fail = accountRepo.validateAndSaveAccount("Bad", "vcp_bad_token_0000000000");
        assertFalse(fail.isSuccess());
        assertEquals(401, fail.getHttpStatus());
    }

    @Test
    public void paginationFetchesMultiplePagesOfProjects() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"projects\":[{\"id\":\"prj_1\",\"name\":\"alpha\"}],\"pagination\":{\"count\":1,\"next\":170000}}"));
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"projects\":[{\"id\":\"prj_2\",\"name\":\"beta\"}],\"pagination\":{\"count\":1,\"next\":null}}"));

        ApiResult<List<VercelProject>> res = projectRepo.fetchProjects(null, true);
        assertTrue(res.isSuccess());
        assertEquals(2, res.getData().size());
        assertEquals("alpha", res.getData().get(0).getName());
        assertEquals("beta", res.getData().get(1).getName());
        assertEquals(2, server.getRequestCount());
    }

    @Test
    public void mobileFileUploadAndDeploymentCreationFlow() throws Exception {
        byte[] content = "<html>VEROPS</html>".getBytes(StandardCharsets.UTF_8);
        String sha = Sha1Utils.sha1Hex(content);
        AppModels.LocalProjectFile file = new AppModels.LocalProjectFile("index.html", content, sha, content.length);
        AppModels.PreflightConfig preflight = new AppModels.PreflightConfig();
        preflight.setProjectName("mobile-site");
        preflight.setTarget("production");
        preflight.getPendingEnvVars().add(new EnvVariable.UpsertEnvRequest(
                "NEXT_PUBLIC_ENV", "prod", "plain", Collections.singletonList("production"), null));

        // 1. Env var upsert, 2. File upload, 3. Create deployment
        server.enqueue(new MockResponse().setResponseCode(200).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(200).setBody("{}"));
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"id\":\"dpl_mobile_1\",\"name\":\"mobile-site\",\"url\":\"mobile-site.vercel.app\",\"readyState\":\"QUEUED\"}"));

        ApiResult<VercelDeployment> res = deploymentRepo.deployLocalFiles(
                "mobile-site", Collections.singletonList(file), preflight, null);
        assertTrue(res.isSuccess());
        assertEquals("dpl_mobile_1", res.getData().getUid());

        RecordedRequest envReq = server.takeRequest();
        assertTrue(envReq.getPath().contains("/v10/projects/mobile-site/env"));
        RecordedRequest uploadReq = server.takeRequest();
        assertEquals("/v2/files", uploadReq.getPath());
        assertEquals(sha, uploadReq.getHeader("x-vercel-digest"));
        RecordedRequest deployReq = server.takeRequest();
        assertTrue(deployReq.getPath().contains("/v13/deployments"));
    }

    @Test
    public void envVarsAndDomainCrudAndDnsRecordsWork() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"envs\":[{\"id\":\"env_1\",\"key\":\"DB_URL\",\"value\":\"***\",\"type\":\"sensitive\",\"target\":[\"production\"]}]}"));
        ApiResult<List<EnvVariable>> envs = envVarRepo.fetchEnvVars("prj_1");
        assertTrue(envs.isSuccess());
        assertTrue(envs.getData().get(0).isSensitiveOrMasked());

        server.enqueue(new MockResponse().setResponseCode(200).setBody("{\"name\":\"verops.dev\",\"verified\":false}"));
        ApiResult<ProjectDomain> domRes = domainRepo.addDomain("prj_1", "verops.dev", null, null);
        assertTrue(domRes.isSuccess());
        assertEquals("verops.dev", domRes.getData().getName());

        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"records\":[{\"id\":\"rec_1\",\"name\":\"@\",\"type\":\"A\",\"value\":\"76.76.21.21\",\"ttl\":60}]}"));
        ApiResult<List<ProjectDomain.DnsRecord>> dnsRes = domainRepo.fetchDnsRecords("verops.dev");
        assertTrue(dnsRes.isSuccess());
        assertEquals("76.76.21.21", dnsRes.getData().get(0).getValue());
    }

    @Test
    public void buildLogsNdjsonAndTelegramWebhookSetupWork() throws Exception {
        String ndjson = "{\"type\":\"stdout\",\"created\":1700000,\"payload\":{\"text\":\"npm run build\"}}\n"
                + "{\"type\":\"stderr\",\"created\":1700001,\"payload\":{\"text\":\"Build completed\"}}\n";
        server.enqueue(new MockResponse().setResponseCode(200).setBody(ndjson));
        ApiResult<List<DeploymentEvent>> logs = deploymentRepo.fetchBuildLogs("dpl_1", false);
        assertTrue(logs.isSuccess());
        assertEquals(2, logs.getData().size());
        assertEquals("npm run build", logs.getData().get(0).getText());

        // Telegram validate getMe + setWebhook + template generation
        server.enqueue(new MockResponse().setResponseCode(200).setBody(
                "{\"ok\":true,\"result\":{\"id\":777,\"is_bot\":true,\"first_name\":\"VEROPS\",\"username\":\"verops_bot\"}}"));
        ApiResult<TelegramModels.TelegramUser> me = telegramRepo.validateBotToken("1234567:AAHTestTokenForMockServer");
        assertTrue(me.isSuccess());
        assertEquals("verops_bot", me.getData().getUsername());

        String handlerJs = telegramRepo.generateWebhookHandlerSource("command_router");
        assertTrue(handlerJs.contains("x-telegram-bot-api-secret-token"));
        assertFalse(handlerJs.contains("getUpdates")); // Strictly webhook, no polling

        server.enqueue(new MockResponse().setResponseCode(200).setBody("{\"ok\":true,\"result\":true}"));
        ApiResult<Boolean> wh = telegramRepo.setWebhook("1234567:AAHTestTokenForMockServer",
                "https://verops-bot.vercel.app/api/webhook", "sec_123");
        assertTrue(wh.isSuccess());
    }

    @Test
    public void permissionErrorsAndRateLimitAreHandledGracefully() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403).setBody(
                "{\"error\":{\"code\":\"forbidden\",\"message\":\"Pro plan required for WAF\"}}"));
        ApiResult<List<VercelProject>> permRes = projectRepo.fetchProjects(null, false);
        assertFalse(permRes.isSuccess());
        assertTrue(permRes.isPermissionOrPlanRestricted());
        assertNotNull(permRes.getDashboardFallbackUrl());

        server.enqueue(new MockResponse().setResponseCode(429)
                .addHeader("X-RateLimit-Limit", "100")
                .addHeader("X-RateLimit-Remaining", "0")
                .setBody("{\"error\":{\"code\":\"rate_limited\",\"message\":\"Too many requests\"}}"));
        ApiResult<List<VercelProject>> rateRes = projectRepo.fetchProjects(null, false);
        assertFalse(rateRes.isSuccess());
        assertEquals(429, rateRes.getHttpStatus());
        assertTrue(inspectorBuffer.getRateLimitSummary().contains("0 / 100"));

        // Verify live token never leaks into inspector logs
        for (AppModels.ApiLogEntry entry : inspectorBuffer.getEntries()) {
            assertFalse(entry.getEndpoint().contains("vcp_live_test_token"));
            assertFalse(entry.getSummary().contains("vcp_live_test_token"));
        }
    }
}
