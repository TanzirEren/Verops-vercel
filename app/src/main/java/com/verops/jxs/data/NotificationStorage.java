package com.verops.jxs.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.utility.LogRedactor;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NotificationStorage {
    private static final String PREFS_NAME = "verops_notifications";
    private static final String KEY_ITEMS = "items_json";
    private static final int MAX_ITEMS = 80;

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public NotificationStorage(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public synchronized List<AppModels.AppNotification> getAll() {
        String json = prefs.getString(KEY_ITEMS, "[]");
        Type type = new TypeToken<List<AppModels.AppNotification>>() {}.getType();
        List<AppModels.AppNotification> items = gson.fromJson(json, type);
        return items != null ? items : new ArrayList<>();
    }

    public synchronized void add(String title, String message, String severity) {
        List<AppModels.AppNotification> list = getAll();
        list.add(0, new AppModels.AppNotification(
                UUID.randomUUID().toString(),
                LogRedactor.redact(title),
                LogRedactor.redact(message),
                severity,
                System.currentTimeMillis(),
                false
        ));
        if (list.size() > MAX_ITEMS) {
            list = new ArrayList<>(list.subList(0, MAX_ITEMS));
        }
        prefs.edit().putString(KEY_ITEMS, gson.toJson(list)).apply();
    }

    public synchronized void markAllRead() {
        List<AppModels.AppNotification> list = getAll();
        for (AppModels.AppNotification n : list) {
            n.setRead(true);
        }
        prefs.edit().putString(KEY_ITEMS, gson.toJson(list)).apply();
    }

    public synchronized void clear() {
        prefs.edit().putString(KEY_ITEMS, "[]").apply();
    }

    public synchronized int getUnreadCount() {
        int count = 0;
        for (AppModels.AppNotification n : getAll()) {
            if (!n.isRead()) count++;
        }
        return count;
    }
}
