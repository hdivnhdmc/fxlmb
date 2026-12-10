package com.fxnl.launcher.auth;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import com.fxnl.launcher.logs.LogManager;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class TokenStorage {
    private static final String FILE_NAME = "fxnl_secure_tokens";
    private static final String KEY_ACCOUNTS = "accounts_json";
    private static final String KEY_ACTIVE_UUID = "active_uuid";

    private final SharedPreferences securePrefs;
    private final Gson gson = new Gson();

    public TokenStorage(Context context) {
        SharedPreferences prefs;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            prefs = EncryptedSharedPreferences.create(
                    context,
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            LogManager.getInstance(context).e("TokenStorage", "Falling back to private SharedPreferences", e);
            prefs = context.getSharedPreferences(FILE_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        this.securePrefs = prefs;
    }

    public List<MinecraftAccount> loadAccounts() {
        String json = securePrefs.getString(KEY_ACCOUNTS, "[]");
        Type listType = new TypeToken<List<MinecraftAccount>>() {}.getType();
        List<MinecraftAccount> list = gson.fromJson(json, listType);
        return list != null ? list : new ArrayList<>();
    }

    public void saveAccounts(List<MinecraftAccount> accounts) {
        securePrefs.edit().putString(KEY_ACCOUNTS, gson.toJson(accounts)).apply();
    }

    public String getActiveUuid() {
        return securePrefs.getString(KEY_ACTIVE_UUID, "");
    }

    public void setActiveUuid(String uuid) {
        securePrefs.edit().putString(KEY_ACTIVE_UUID, uuid == null ? "" : uuid).apply();
    }
}
