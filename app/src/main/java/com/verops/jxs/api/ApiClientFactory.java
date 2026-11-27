package com.verops.jxs.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.verops.jxs.data.AccountStorage;
import com.verops.jxs.utility.LogRedactor;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClientFactory {
    public static final String VERCEL_BASE_URL = "https://api.vercel.com/";
    public static final String GITHUB_BASE_URL = "https://api.github.com/";
    public static final String TELEGRAM_BASE_URL = "https://api.telegram.org/";

    private final AccountStorage accountStorage;
    private final ApiRequestInspectorBuffer inspectorBuffer;
    private final Gson gson = new GsonBuilder().setLenient().create();
    private final VercelApiService vercelApiService;
    private final TelegramApiService telegramApiService;
    private final GitHubApiService gitHubApiService;

    public ApiClientFactory(AccountStorage accountStorage, ApiRequestInspectorBuffer inspectorBuffer) {
        this(accountStorage, inspectorBuffer, VERCEL_BASE_URL, TELEGRAM_BASE_URL, GITHUB_BASE_URL);
    }

    public ApiClientFactory(AccountStorage accountStorage, ApiRequestInspectorBuffer inspectorBuffer,
                            String vercelBaseUrl, String telegramBaseUrl, String githubBaseUrl) {
        this.accountStorage = accountStorage;
        this.inspectorBuffer = inspectorBuffer;

        OkHttpClient vercelClient = buildOkHttpClient(true);
        OkHttpClient plainClient = buildOkHttpClient(false);

        this.vercelApiService = new Retrofit.Builder()
                .baseUrl(vercelBaseUrl)
                .client(vercelClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(VercelApiService.class);

        this.telegramApiService = new Retrofit.Builder()
                .baseUrl(telegramBaseUrl)
                .client(plainClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(TelegramApiService.class);

        this.gitHubApiService = new Retrofit.Builder()
                .baseUrl(githubBaseUrl)
                .client(plainClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(GitHubApiService.class);
    }

    private OkHttpClient buildOkHttpClient(boolean attachVercelBearer) {
        return new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(new Interceptor() {
                    @Override
                    public Response intercept(Chain chain) throws IOException {
                        Request original = chain.request();
                        Request.Builder builder = original.newBuilder()
                                .header("Accept", "application/json")
                                .header("User-Agent", "VEROPS-Android-TENIx/1.0");
                        if (attachVercelBearer) {
                            String token = accountStorage.getActiveToken();
                            if (token != null && !token.isEmpty()) {
                                builder.header("Authorization", "Bearer " + token);
                            }
                        }
                        Request req = builder.build();
                        long start = System.currentTimeMillis();
                        try {
                            Response res = chain.proceed(req);
                            long dur = System.currentTimeMillis() - start;
                            String limit = res.header("X-RateLimit-Limit");
                            String rem = res.header("X-RateLimit-Remaining");
                            String reset = res.header("X-RateLimit-Reset");
                            inspectorBuffer.record(
                                    req.method(),
                                    LogRedactor.redact(req.url().encodedPath()),
                                    res.code(),
                                    dur,
                                    limit,
                                    rem,
                                    reset,
                                    res.isSuccessful() ? "OK" : ("HTTP " + res.code())
                            );
                            return res;
                        } catch (IOException e) {
                            long dur = System.currentTimeMillis() - start;
                            inspectorBuffer.record(
                                    req.method(),
                                    LogRedactor.redact(req.url().encodedPath()),
                                    0,
                                    dur,
                                    null,
                                    null,
                                    null,
                                    "IO Error: " + LogRedactor.redact(e.getMessage())
                            );
                            throw e;
                        }
                    }
                })
                .build();
    }

    public VercelApiService vercel() { return vercelApiService; }
    public TelegramApiService telegram() { return telegramApiService; }
    public GitHubApiService github() { return gitHubApiService; }

    public VercelApiService createAdHocVercelClientWithToken(String rawToken, String baseUrl) {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request req = chain.request().newBuilder()
                            .header("Accept", "application/json")
                            .header("Authorization", "Bearer " + rawToken)
                            .header("User-Agent", "VEROPS-Android-TENIx/1.0")
                            .build();
                    long start = System.currentTimeMillis();
                    Response res = chain.proceed(req);
                    inspectorBuffer.record(
                            req.method(),
                            LogRedactor.redact(req.url().encodedPath()),
                            res.code(),
                            System.currentTimeMillis() - start,
                            res.header("X-RateLimit-Limit"),
                            res.header("X-RateLimit-Remaining"),
                            res.header("X-RateLimit-Reset"),
                            "Token Verification"
                    );
                    return res;
                })
                .build();
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(VercelApiService.class);
    }
}
