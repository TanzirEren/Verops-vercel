package com.verops.jxs.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verops.jxs.model.VercelAccount;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class AccountStorage {
    private static final String PREFS_NAME = "verops_secure_accounts";
    private static final String KEY_ACCOUNTS_JSON = "accounts_json";
    private static final String KEY_ACTIVE_ACCOUNT_ID = "active_account_id";
    private static final String KEY_TOKEN_PREFIX = "enc_pat_";

    private final SharedPreferences prefs;
    private final KeystoreCryptoManager crypto;
    private final Gson gson = new Gson();

    public AccountStorage(Context context, KeystoreCryptoManager crypto) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.crypto = crypto;
    }

    public synchronized List<VercelAccount> getAccounts() {
        String json = prefs.getString(KEY_ACCOUNTS_JSON, "[]");
        Type type = new TypeToken<List<VercelAccount>>() {}.getType();
        List<VercelAccount> list = gson.fromJson(json, type);
        return list != null ? list : new ArrayList<>();
    }

    public synchronized void saveAccount(VercelAccount account, String rawToken) {
        List<VercelAccount> accounts = getAccounts();
        boolean updated = false;
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).getId().equals(account.getId())) {
                accounts.set(i, account);
                updated = true;
                break;
            }
        }
        if (!updated) {
            accounts.add(account);
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_ACCOUNTS_JSON, gson.toJson(accounts));
        if (rawToken != null && !rawToken.isEmpty()) {
            editor.putString(KEY_TOKEN_PREFIX + account.getId(), crypto.encrypt(rawToken));
        }
        if (getActiveAccountId() == null || getActiveAccountId().isEmpty()) {
            editor.putString(KEY_ACTIVE_ACCOUNT_ID, account.getId());
        }
        editor.apply();
    }

    public synchronized void updateAccountMetadata(VercelAccount account) {
        saveAccount(account, null);
    }

    public synchronized void removeAccount(String accountId) {
        List<VercelAccount> accounts = getAccounts();
        List<VercelAccount> remaining = new ArrayList<>();
        for (VercelAccount acc : accounts) {
            if (!acc.getId().equals(accountId)) {
                remaining.add(acc);
            }
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_ACCOUNTS_JSON, gson.toJson(remaining));
        editor.remove(KEY_TOKEN_PREFIX + accountId);
        if (accountId.equals(getActiveAccountId())) {
            String nextId = remaining.isEmpty() ? "" : remaining.get(0).getId();
            editor.putString(KEY_ACTIVE_ACCOUNT_ID, nextId);
        }
        editor.apply();
    }

    public synchronized String getActiveAccountId() {
        return prefs.getString(KEY_ACTIVE_ACCOUNT_ID, "");
    }

    public synchronized void setActiveAccountId(String accountId) {
        prefs.edit().putString(KEY_ACTIVE_ACCOUNT_ID, accountId != null ? accountId : "").apply();
    }

    public synchronized VercelAccount getActiveAccount() {
        String activeId = getActiveAccountId();
        List<VercelAccount> accounts = getAccounts();
        for (VercelAccount acc : accounts) {
            if (acc.getId().equals(activeId)) {
                return acc;
            }
        }
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public synchronized String getDecryptedToken(String accountId) {
        if (accountId == null || accountId.isEmpty()) return "";
        String enc = prefs.getString(KEY_TOKEN_PREFIX + accountId, "");
        return crypto.decrypt(enc);
    }

    public synchronized String getActiveToken() {
        VercelAccount active = getActiveAccount();
        if (active == null || active.isDemo()) return "";
        return getDecryptedToken(active.getId());
    }
}
