package com.verops.jxs;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiRequestInspectorBuffer;
import com.verops.jxs.data.AccountStorage;
import com.verops.jxs.data.KeystoreCryptoManager;
import com.verops.jxs.data.NotificationStorage;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.data.TelegramConfigStorage;
import com.verops.jxs.repository.AccountRepository;
import com.verops.jxs.repository.DeploymentRepository;
import com.verops.jxs.repository.DomainRepository;
import com.verops.jxs.repository.EnvVarRepository;
import com.verops.jxs.repository.InfraToolsRepository;
import com.verops.jxs.repository.ProjectRepository;
import com.verops.jxs.repository.TelegramBotRepository;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppContainer {
    public final KeystoreCryptoManager cryptoManager;
    public final AccountStorage accountStorage;
    public final SettingsStorage settingsStorage;
    public final NotificationStorage notificationStorage;
    public final TelegramConfigStorage telegramConfigStorage;
    public final ApiRequestInspectorBuffer inspectorBuffer;
    public final ApiClientFactory apiClientFactory;

    public final AccountRepository accountRepository;
    public final ProjectRepository projectRepository;
    public final EnvVarRepository envVarRepository;
    public final DeploymentRepository deploymentRepository;
    public final DomainRepository domainRepository;
    public final InfraToolsRepository infraToolsRepository;
    public final TelegramBotRepository telegramBotRepository;

    public final ExecutorService ioExecutor = Executors.newFixedThreadPool(4);
    public final Handler mainHandler = new Handler(Looper.getMainLooper());

    public AppContainer(Context context) {
        this.cryptoManager = new KeystoreCryptoManager();
        this.accountStorage = new AccountStorage(context, cryptoManager);
        this.settingsStorage = new SettingsStorage(context);
        this.notificationStorage = new NotificationStorage(context);
        this.telegramConfigStorage = new TelegramConfigStorage(context, cryptoManager);
        this.inspectorBuffer = new ApiRequestInspectorBuffer();
        this.apiClientFactory = new ApiClientFactory(accountStorage, inspectorBuffer);

        this.accountRepository = new AccountRepository(accountStorage, settingsStorage, notificationStorage, apiClientFactory);
        this.projectRepository = new ProjectRepository(apiClientFactory, accountRepository, settingsStorage);
        this.envVarRepository = new EnvVarRepository(apiClientFactory, accountRepository, settingsStorage);
        this.deploymentRepository = new DeploymentRepository(apiClientFactory, accountRepository, envVarRepository, settingsStorage, notificationStorage);
        this.domainRepository = new DomainRepository(apiClientFactory, accountRepository, settingsStorage);
        this.infraToolsRepository = new InfraToolsRepository(apiClientFactory, accountRepository, settingsStorage);
        this.telegramBotRepository = new TelegramBotRepository(apiClientFactory, telegramConfigStorage, deploymentRepository, envVarRepository, settingsStorage, notificationStorage);
    }

    public void runAsync(Runnable background, Runnable onComplete) {
        ioExecutor.execute(() -> {
            background.run();
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }
}
