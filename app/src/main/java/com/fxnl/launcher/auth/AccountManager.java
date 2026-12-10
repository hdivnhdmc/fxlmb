package com.fxnl.launcher.auth;

import android.content.Context;
import java.util.List;
import java.util.UUID;

public class AccountManager {
    private static AccountManager instance;
    private final TokenStorage storage;
    private final MicrosoftAuthManager msa;
    private final List<MinecraftAccount> accounts;

    private AccountManager(Context context) {
        this.storage = new TokenStorage(context);
        this.msa = new MicrosoftAuthManager(context);
        this.accounts = storage.loadAccounts();
    }

    public static synchronized AccountManager getInstance(Context context) {
        if (instance == null) {
            instance = new AccountManager(context.getApplicationContext());
        }
        return instance;
    }

    public List<MinecraftAccount> getAccounts() {
        return accounts;
    }

    public MinecraftAccount getActiveAccount() {
        String activeId = storage.getActiveUuid();
        for (MinecraftAccount a : accounts) {
            if (a.uuid != null && a.uuid.equals(activeId)) {
                return a;
            }
        }
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public void addOrUpdateAccount(MinecraftAccount acc) {
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).uuid != null && accounts.get(i).uuid.equals(acc.uuid)) {
                accounts.set(i, acc);
                storage.saveAccounts(accounts);
                storage.setActiveUuid(acc.uuid);
                return;
            }
        }
        accounts.add(acc);
        storage.saveAccounts(accounts);
        storage.setActiveUuid(acc.uuid);
    }

    public void setActiveAccount(String uuid) {
        storage.setActiveUuid(uuid);
    }

    public void removeAccount(String uuid) {
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).uuid != null && accounts.get(i).uuid.equals(uuid)) {
                accounts.remove(i);
                break;
            }
        }
        storage.saveAccounts(accounts);
        if (uuid != null && uuid.equals(storage.getActiveUuid())) {
            storage.setActiveUuid(accounts.isEmpty() ? "" : accounts.get(0).uuid);
        }
    }

    public MinecraftAccount createDemoAccount(String username) {
        MinecraftAccount demo = new MinecraftAccount();
        demo.username = (username == null || username.trim().isEmpty()) ? "Player" : username.trim();
        demo.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + demo.username).getBytes()).toString().replace("-", "");
        demo.accessToken = "0";
        demo.refreshToken = "";
        demo.expiresAtMs = Long.MAX_VALUE;
        demo.accountType = "demo";
        addOrUpdateAccount(demo);
        return demo;
    }

    public MinecraftAccount ensureValidSession(MinecraftAccount acc) throws Exception {
        if (acc == null) return null;
        if ("msa".equals(acc.accountType) && acc.isExpired()) {
            MinecraftAccount refreshed = msa.refreshSession(acc);
            addOrUpdateAccount(refreshed);
            return refreshed;
        }
        return acc;
    }

    public MicrosoftAuthManager getMicrosoftAuthManager() {
        return msa;
    }
}
