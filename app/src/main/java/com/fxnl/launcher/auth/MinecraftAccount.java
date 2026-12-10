package com.fxnl.launcher.auth;

public class MinecraftAccount {
    public String uuid;
    public String username;
    public String accessToken;
    public String refreshToken;
    public long expiresAtMs;
    public String skinUrl;
    public String accountType; // "msa" or "demo"

    public boolean isExpired() {
        return "msa".equals(accountType) && System.currentTimeMillis() >= expiresAtMs;
    }

    public String getAvatarUrl() {
        if (uuid == null || uuid.isEmpty()) return "";
        return "https://mc-heads.net/avatar/" + uuid + "/128";
    }
}
