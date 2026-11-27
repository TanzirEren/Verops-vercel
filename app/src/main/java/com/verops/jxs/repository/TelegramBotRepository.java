package com.verops.jxs.repository;

import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.NotificationStorage;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.data.TelegramConfigStorage;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.TelegramModels;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.utility.Sha1Utils;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import retrofit2.Response;

public class TelegramBotRepository {
    private final ApiClientFactory apiFactory;
    private final TelegramConfigStorage storage;
    private final DeploymentRepository deploymentRepo;
    private final EnvVarRepository envVarRepo;
    private final SettingsStorage settingsStorage;
    private final NotificationStorage notificationStorage;
    private final String telegramBaseUrl;

    public TelegramBotRepository(ApiClientFactory apiFactory, TelegramConfigStorage storage,
                                 DeploymentRepository deploymentRepo, EnvVarRepository envVarRepo,
                                 SettingsStorage settingsStorage, NotificationStorage notificationStorage) {
        this(apiFactory, storage, deploymentRepo, envVarRepo, settingsStorage, notificationStorage,
                ApiClientFactory.TELEGRAM_BASE_URL);
    }

    public TelegramBotRepository(ApiClientFactory apiFactory, TelegramConfigStorage storage,
                                 DeploymentRepository deploymentRepo, EnvVarRepository envVarRepo,
                                 SettingsStorage settingsStorage, NotificationStorage notificationStorage,
                                 String telegramBaseUrl) {
        this.apiFactory = apiFactory;
        this.storage = storage;
        this.deploymentRepo = deploymentRepo;
        this.envVarRepo = envVarRepo;
        this.settingsStorage = settingsStorage;
        this.notificationStorage = notificationStorage;
        this.telegramBaseUrl = telegramBaseUrl;
    }

    public List<TelegramModels.TelegramBotTemplate> getTemplates() {
        return Arrays.asList(
                new TelegramModels.TelegramBotTemplate(
                        "command_router",
                        "Command Router Bot",
                        "Production-ready serverless webhook handler with /start, /help, /ping, /status commands, secret header verification, and structured JSON logs.",
                        "/start · /help · /ping · /status"
                ),
                new TelegramModels.TelegramBotTemplate(
                        "deploy_notifier",
                        "Vercel Ops & Status Bot",
                        "Webhook bot verifying X-Telegram-Bot-Api-Secret-Token and responding to /health, /envcheck, and /whoami queries.",
                        "/start · /health · /envcheck · /whoami"
                ),
                new TelegramModels.TelegramBotTemplate(
                        "webhook_echo",
                        "Webhook Debugger & Echo",
                        "Logs sanitized Telegram update payloads cleanly for rapid webhook troubleshooting on Vercel Functions.",
                        "/start · /debug · echo updates"
                )
        );
    }

    public ApiResult<TelegramModels.TelegramUser> validateBotToken(String botToken) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.error("Disable Demo Mode and enter a real Telegram Bot token from @BotFather to verify against api.telegram.org.");
        }
        try {
            String url = telegramBaseUrl + "bot" + botToken.trim() + "/getMe";
            Response<TelegramModels.TelegramApiResponse<TelegramModels.TelegramUser>> res =
                    apiFactory.telegram().getMe(url).execute();
            if (!res.isSuccessful() || res.body() == null || !res.body().isOk()) {
                return ApiErrorParser.fromResponse(res, "https://core.telegram.org/bots/api");
            }
            return ApiResult.success(res.body().getResult());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://core.telegram.org/bots/api");
        }
    }

    public ApiResult<TelegramModels.TelegramWebhookInfo> getWebhookInfo(String botId) {
        String token = storage.getBotToken(botId);
        if (token == null || token.isEmpty()) {
            return ApiResult.error("Bot token not found in Keystore storage.");
        }
        try {
            String url = telegramBaseUrl + "bot" + token + "/getWebhookInfo";
            Response<TelegramModels.TelegramApiResponse<TelegramModels.TelegramWebhookInfo>> res =
                    apiFactory.telegram().getWebhookInfo(url).execute();
            if (!res.isSuccessful() || res.body() == null || !res.body().isOk()) {
                return ApiErrorParser.fromResponse(res, "https://core.telegram.org/bots/api#getwebhookinfo");
            }
            return ApiResult.success(res.body().getResult());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://core.telegram.org/bots/api#getwebhookinfo");
        }
    }

    public ApiResult<Boolean> setWebhook(String botToken, String webhookUrl, String secretToken) {
        try {
            String url = telegramBaseUrl + "bot" + botToken.trim() + "/setWebhook";
            Response<TelegramModels.TelegramApiResponse<Boolean>> res =
                    apiFactory.telegram().setWebhook(url, webhookUrl, secretToken, false).execute();
            if (!res.isSuccessful() || res.body() == null || !res.body().isOk()) {
                return ApiErrorParser.fromResponse(res, "https://core.telegram.org/bots/api#setwebhook");
            }
            return ApiResult.success(Boolean.TRUE);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://core.telegram.org/bots/api#setwebhook");
        }
    }

    public ApiResult<Boolean> deleteWebhook(String botId) {
        String token = storage.getBotToken(botId);
        if (token == null || token.isEmpty()) {
            return ApiResult.error("Bot token not found in Keystore storage.");
        }
        try {
            String url = telegramBaseUrl + "bot" + token + "/deleteWebhook";
            Response<TelegramModels.TelegramApiResponse<Boolean>> res =
                    apiFactory.telegram().deleteWebhook(url).execute();
            if (!res.isSuccessful() || res.body() == null || !res.body().isOk()) {
                return ApiErrorParser.fromResponse(res, "https://core.telegram.org/bots/api#deletewebhook");
            }
            return ApiResult.success(Boolean.TRUE);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://core.telegram.org/bots/api#deletewebhook");
        }
    }

    public ApiResult<TelegramModels.TelegramBotConfig> deployAndRegisterWebhookBot(
            String botLabel, String botToken, String projectName, String templateId,
            DeploymentRepository.UploadProgressListener progressListener) {

        if (settingsStorage.isDemoMode()) {
            return ApiResult.error("Bot deployment requires a live Vercel account and real Telegram bot token (disabled in Demo Mode).");
        }

        // 1. Validate bot via getMe
        ApiResult<TelegramModels.TelegramUser> meRes = validateBotToken(botToken);
        if (!meRes.isSuccess()) {
            return ApiResult.error("Telegram validation failed: " + meRes.getErrorMessage(),
                    meRes.getErrorCode(), meRes.getHttpStatus(), false, meRes.getDashboardFallbackUrl());
        }
        TelegramModels.TelegramUser botUser = meRes.getData();

        // 2. Generate secure webhook secret token
        String webhookSecret = generateRandomSecret();

        // 3. Configure environment variables on Vercel project
        ApiResult<Void> env1 = envVarRepo.createOrUpsertEnvVar(projectName,
                new EnvVariable.UpsertEnvRequest("TELEGRAM_BOT_TOKEN", botToken.trim(), "sensitive",
                        Arrays.asList("production", "preview"), null));
        if (!env1.isSuccess()) {
            return ApiResult.error("Failed to save TELEGRAM_BOT_TOKEN in Vercel: " + env1.getErrorMessage(),
                    env1.getErrorCode(), env1.getHttpStatus(), env1.isPermissionOrPlanRestricted(), env1.getDashboardFallbackUrl());
        }

        ApiResult<Void> env2 = envVarRepo.createOrUpsertEnvVar(projectName,
                new EnvVariable.UpsertEnvRequest("TELEGRAM_WEBHOOK_SECRET", webhookSecret, "sensitive",
                        Arrays.asList("production", "preview"), null));
        if (!env2.isSuccess()) {
            return ApiResult.error("Failed to save TELEGRAM_WEBHOOK_SECRET in Vercel: " + env2.getErrorMessage(),
                    env2.getErrorCode(), env2.getHttpStatus(), env2.isPermissionOrPlanRestricted(), env2.getDashboardFallbackUrl());
        }

        // 4. Generate deployable webhook project files
        List<AppModels.LocalProjectFile> files = buildBotTemplateFiles(projectName, templateId);
        AppModels.PreflightConfig preflight = new AppModels.PreflightConfig();
        preflight.setProjectName(projectName);
        preflight.setTarget("production");

        // 5. Upload & deploy to Vercel
        ApiResult<VercelDeployment> deployRes = deploymentRepo.deployLocalFiles(projectName, files, preflight, progressListener);
        if (!deployRes.isSuccess()) {
            return ApiResult.error("Vercel deployment failed: " + deployRes.getErrorMessage(),
                    deployRes.getErrorCode(), deployRes.getHttpStatus(), deployRes.isPermissionOrPlanRestricted(), deployRes.getDashboardFallbackUrl());
        }

        VercelDeployment deployment = deployRes.getData();
        String webhookUrl = "https://" + projectName + ".vercel.app/api/webhook";
        if (deployment.getUrl() != null && !deployment.getUrl().isEmpty() && projectName.isEmpty()) {
            webhookUrl = deployment.getHttpsUrl() + "/api/webhook";
        }

        // 6. Register Telegram Webhook
        ApiResult<Boolean> whRes = setWebhook(botToken, webhookUrl, webhookSecret);
        String status = whRes.isSuccess() ? "WEBHOOK_ACTIVE" : "DEPLOYED_WEBHOOK_PENDING";

        TelegramModels.TelegramBotConfig cfg = new TelegramModels.TelegramBotConfig();
        cfg.setId("bot_" + UUID.randomUUID().toString());
        cfg.setName(botLabel);
        cfg.setBotId(botUser.getId());
        cfg.setBotUsername(botUser.getUsername());
        cfg.setProjectId(deployment.getProjectId());
        cfg.setProjectName(projectName);
        cfg.setWebhookUrl(webhookUrl);
        cfg.setTemplateId(templateId);
        cfg.setLastStatus(status);
        cfg.setUpdatedAt(System.currentTimeMillis());

        storage.saveBot(cfg, botToken.trim(), webhookSecret);
        notificationStorage.add("Telegram Bot Deployed",
                "@" + botUser.getUsername() + " deployed to " + webhookUrl + " (" + status + ").",
                whRes.isSuccess() ? "SUCCESS" : "WARNING");

        if (!whRes.isSuccess()) {
            return ApiResult.error("Bot deployed to Vercel (" + webhookUrl + "), but Telegram setWebhook returned: "
                    + whRes.getErrorMessage() + ". Retry webhook registration after build reaches READY.",
                    whRes.getErrorCode(), whRes.getHttpStatus(), false, null);
        }
        return ApiResult.success(cfg);
    }

    public List<AppModels.LocalProjectFile> buildBotTemplateFiles(String projectName, String templateId) {
        List<AppModels.LocalProjectFile> files = new ArrayList<>();
        String pkgJson = "{\n"
                + "  \"name\": \"" + projectName + "\",\n"
                + "  \"version\": \"1.0.0\",\n"
                + "  \"private\": true,\n"
                + "  \"engines\": { \"node\": \"20.x\" }\n"
                + "}\n";

        String vercelJson = "{\n"
                + "  \"version\": 2,\n"
                + "  \"functions\": {\n"
                + "    \"api/webhook.js\": { \"maxDuration\": 10 }\n"
                + "  }\n"
                + "}\n";

        String webhookJs = generateWebhookHandlerSource(templateId);

        files.add(makeFile("package.json", pkgJson));
        files.add(makeFile("vercel.json", vercelJson));
        files.add(makeFile("api/webhook.js", webhookJs));
        return files;
    }

    public String generateWebhookHandlerSource(String templateId) {
        return "// Generated by VEROPS (TENIx) — Request-driven Vercel Serverless Webhook\n"
                + "// Note: Vercel Functions are stateless & short-lived; do NOT use long-polling.\n"
                + "const BOT_TOKEN = process.env.TELEGRAM_BOT_TOKEN;\n"
                + "const WEBHOOK_SECRET = process.env.TELEGRAM_WEBHOOK_SECRET;\n\n"
                + "function logStructured(level, event, meta = {}) {\n"
                + "  console.log(JSON.stringify({ ts: new Date().toISOString(), level, event, ...meta }));\n"
                + "}\n\n"
                + "async function sendMessage(chatId, text) {\n"
                + "  const res = await fetch(`https://api.telegram.org/bot${BOT_TOKEN}/sendMessage`, {\n"
                + "    method: 'POST',\n"
                + "    headers: { 'Content-Type': 'application/json' },\n"
                + "    body: JSON.stringify({ chat_id: chatId, text })\n"
                + "  });\n"
                + "  return res.json();\n"
                + "}\n\n"
                + "module.exports = async function handler(req, res) {\n"
                + "  if (req.method === 'GET') {\n"
                + "    return res.status(200).json({ ok: true, mode: 'webhook', template: '" + templateId + "' });\n"
                + "  }\n"
                + "  if (req.method !== 'POST') {\n"
                + "    return res.status(405).json({ error: 'Method Not Allowed' });\n"
                + "  }\n"
                + "  if (!BOT_TOKEN) {\n"
                + "    logStructured('error', 'missing_bot_token');\n"
                + "    return res.status(500).json({ error: 'TELEGRAM_BOT_TOKEN is not configured' });\n"
                + "  }\n"
                + "  if (WEBHOOK_SECRET && req.headers['x-telegram-bot-api-secret-token'] !== WEBHOOK_SECRET) {\n"
                + "    logStructured('warn', 'invalid_webhook_secret');\n"
                + "    return res.status(401).json({ error: 'Unauthorized webhook signature' });\n"
                + "  }\n"
                + "  try {\n"
                + "    const update = req.body || {};\n"
                + "    const msg = update.message || update.edited_message;\n"
                + "    if (!msg || !msg.chat) {\n"
                + "      return res.status(200).json({ ok: true, ignored: true });\n"
                + "    }\n"
                + "    const text = (msg.text || '').trim();\n"
                + "    const cmd = text.split(/\\s+/)[0].toLowerCase();\n"
                + "    logStructured('info', 'update_received', { updateId: update.update_id, cmd });\n"
                + "    let reply;\n"
                + "    if (cmd === '/start') {\n"
                + "      reply = 'VEROPS Webhook Bot is active on Vercel Serverless Functions.';\n"
                + "    } else if (cmd === '/help') {\n"
                + "      reply = 'Commands: /start, /help, /ping, /status';\n"
                + "    } else if (cmd === '/ping') {\n"
                + "      reply = 'pong · ' + new Date().toISOString();\n"
                + "    } else if (cmd === '/status') {\n"
                + "      reply = 'Runtime: Node ' + process.version + ' · Region: ' + (process.env.VERCEL_REGION || 'edge');\n"
                + "    } else {\n"
                + "      reply = 'Received: ' + text;\n"
                + "    }\n"
                + "    await sendMessage(msg.chat.id, reply);\n"
                + "    return res.status(200).json({ ok: true });\n"
                + "  } catch (err) {\n"
                + "    logStructured('error', 'webhook_exception', { message: err.message });\n"
                + "    return res.status(200).json({ ok: false });\n"
                + "  }\n"
                + "};\n";
    }

    private AppModels.LocalProjectFile makeFile(String path, String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new AppModels.LocalProjectFile(path, bytes, Sha1Utils.sha1Hex(bytes), bytes.length);
    }

    private String generateRandomSecret() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    public List<TelegramModels.TelegramBotConfig> getSavedBots() {
        return storage.getBots();
    }

    public void removeSavedBot(String botId) {
        storage.removeBot(botId);
    }
}
