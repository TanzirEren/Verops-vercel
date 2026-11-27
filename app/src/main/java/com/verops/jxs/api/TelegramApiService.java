package com.verops.jxs.api;

import com.verops.jxs.model.TelegramModels;
import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Url;

public interface TelegramApiService {
    @GET
    Call<TelegramModels.TelegramApiResponse<TelegramModels.TelegramUser>> getMe(@Url String fullUrl);

    @GET
    Call<TelegramModels.TelegramApiResponse<TelegramModels.TelegramWebhookInfo>> getWebhookInfo(@Url String fullUrl);

    @FormUrlEncoded
    @POST
    Call<TelegramModels.TelegramApiResponse<Boolean>> setWebhook(
            @Url String fullUrl,
            @Field("url") String webhookUrl,
            @Field("secret_token") String secretToken,
            @Field("drop_pending_updates") boolean dropPendingUpdates
    );

    @POST
    Call<TelegramModels.TelegramApiResponse<Boolean>> deleteWebhook(@Url String fullUrl);
}
