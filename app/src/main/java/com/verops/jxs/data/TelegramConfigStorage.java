package com.verops.jxs.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verops.jxs.model.TelegramModels;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class TelegramConfigStorage {
    private static final String PREFS_NAME = "verops_secure_bots";
    private static final String KEY_BOTS_JSON = "bots_json";
    private static final String KEY_BOT_TOKEN_PREFIX = "enc_bot_token_";
    private static final String KEY_WEBHOOK_SECRET_PREFIX = "enc_wh_secret_";

    private final SharedPreferences prefs;
    private final KeystoreCryptoManager crypto;
    private final Gson gson = new Gson();

    public TelegramConfigStorage(Context context, KeystoreCryptoManager crypto) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.crypto = crypto;
    }

    public synchronized List<TelegramModels.TelegramBotConfig> getBots() {
        String json = prefs.getString(KEY_BOTS_JSON, "[]");
        Type type = new TypeToken<List<TelegramModels.TelegramBotConfig>>() {}.getType();
        List<TelegramModels.TelegramBotConfig> list = gson.fromJson(json, type);
        return list != null ? list : new ArrayList<>();
    }

    public synchronized void saveBot(TelegramModels.TelegramBotConfig bot, String botToken, String webhookSecret) {
        List<TelegramModels.TelegramBotConfig> list = getBots();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(bot.getId())) {
                list.set(i, bot);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(0, bot);

        SharedPreferences.Editor ed = prefs.edit();
        ed.putString(KEY_BOTS_JSON, gson.toJson(list));
        if (botToken != null && !botToken.isEmpty()) {
            ed.putString(KEY_BOT_TOKEN_PREFIX + bot.getId(), crypto.encrypt(botToken));
        }
        if (webhookSecret != null && !webhookSecret.isEmpty()) {
            ed.putString(KEY_WEBHOOK_SECRET_PREFIX + bot.getId(), crypto.encrypt(webhookSecret));
        }
        ed.apply();
    }

    public synchronized void removeBot(String botId) {
        List<TelegramModels.TelegramBotConfig> list = getBots();
        List<TelegramModels.TelegramBotConfig> remaining = new ArrayList<>();
        for (TelegramModels.TelegramBotConfig b : list) {
            if (!b.getId().equals(botId)) remaining.add(b);
        }
        prefs.edit()
                .putString(KEY_BOTS_JSON, gson.toJson(remaining))
                .remove(KEY_BOT_TOKEN_PREFIX + botId)
                .remove(KEY_WEBHOOK_SECRET_PREFIX + botId)
                .apply();
    }

    public synchronized String getBotToken(String botId) {
        return crypto.decrypt(prefs.getString(KEY_BOT_TOKEN_PREFIX + botId, ""));
    }

    public synchronized String getWebhookSecret(String botId) {
        return crypto.decrypt(prefs.getString(KEY_WEBHOOK_SECRET_PREFIX + botId, ""));
    }
}
