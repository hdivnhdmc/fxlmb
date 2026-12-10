package com.fxnl.launcher.auth;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.logs.LogManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.io.IOException;

public class MicrosoftAuthManager {
    // Standard Minecraft Launcher Azure AD public client ID (Device Code Flow)
    private static final String CLIENT_ID = "00000000402b5328";
    private static final String SCOPE = "XboxLive.signin offline_access";
    private static final String DEVICE_CODE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
    private static final String TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
    private static final String XBL_URL = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS_URL = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final String MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private static final String MC_ENTITLEMENTS_URL = "https://api.minecraftservices.com/entitlements/mcstore";
    private static final String MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public static class DeviceCodeResponse {
        public String userCode;
        public String deviceCode;
        public String verificationUri;
        public int expiresIn;
        public int interval;
    }

    private final OkHttpClient http;
    private final LogManager log;

    public MicrosoftAuthManager(Context context) {
        this.http = DownloadManager.getInstance(context).getHttpClient();
        this.log = LogManager.getInstance(context);
    }

    public DeviceCodeResponse startDeviceCodeFlow() throws IOException {
        RequestBody body = new FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("scope", SCOPE)
                .build();
        Request req = new Request.Builder().url(DEVICE_CODE_URL).post(body).build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Device code request failed (" + resp.code() + "): " + raw);
            }
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            DeviceCodeResponse dc = new DeviceCodeResponse();
            dc.userCode = obj.get("user_code").getAsString();
            dc.deviceCode = obj.get("device_code").getAsString();
            dc.verificationUri = obj.get("verification_uri").getAsString();
            dc.expiresIn = obj.get("expires_in").getAsInt();
            dc.interval = obj.has("interval") ? obj.get("interval").getAsInt() : 5;
            return dc;
        }
    }

    public MinecraftAccount pollAndCompleteAuth(DeviceCodeResponse dc) throws IOException, InterruptedException {
        long deadline = System.currentTimeMillis() + dc.expiresIn * 1000L;
        String msaAccess = null;
        String msaRefresh = null;

        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(Math.max(3, dc.interval) * 1000L);
            RequestBody body = new FormBody.Builder()
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .add("client_id", CLIENT_ID)
                    .add("device_code", dc.deviceCode)
                    .build();
            Request req = new Request.Builder().url(TOKEN_URL).post(body).build();
            try (Response resp = http.newCall(req).execute()) {
                String raw = resp.body() != null ? resp.body().string() : "";
                JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
                if (resp.isSuccessful()) {
                    msaAccess = obj.get("access_token").getAsString();
                    msaRefresh = obj.has("refresh_token") ? obj.get("refresh_token").getAsString() : "";
                    break;
                } else {
                    String err = obj.has("error") ? obj.get("error").getAsString() : "unknown";
                    if ("authorization_pending".equals(err) || "slow_down".equals(err)) {
                        continue;
                    }
                    throw new IOException("Microsoft OAuth error: " + err);
                }
            }
        }
        if (msaAccess == null) {
            throw new IOException("Authentication timed out.");
        }
        return completeXboxAndMinecraftChain(msaAccess, msaRefresh);
    }

    public MinecraftAccount refreshSession(MinecraftAccount old) throws IOException {
        if (old == null || old.refreshToken == null || old.refreshToken.isEmpty()) {
            throw new IOException("No refresh token available.");
        }
        RequestBody body = new FormBody.Builder()
                .add("client_id", CLIENT_ID)
                .add("refresh_token", old.refreshToken)
                .add("grant_type", "refresh_token")
                .add("scope", SCOPE)
                .build();
        Request req = new Request.Builder().url(TOKEN_URL).post(body).build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Refresh failed (" + resp.code() + "): " + raw);
            }
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            String msaAccess = obj.get("access_token").getAsString();
            String msaRefresh = obj.has("refresh_token") ? obj.get("refresh_token").getAsString() : old.refreshToken;
            return completeXboxAndMinecraftChain(msaAccess, msaRefresh);
        }
    }

    private MinecraftAccount completeXboxAndMinecraftChain(String msaAccess, String msaRefresh) throws IOException {
        // 1. Xbox Live
        JsonObject xblProps = new JsonObject();
        xblProps.addProperty("AuthMethod", "RPS");
        xblProps.addProperty("SiteName", "user.auth.xboxlive.com");
        xblProps.addProperty("RpsTicket", "d=" + msaAccess);
        JsonObject xblPayload = new JsonObject();
        xblPayload.add("Properties", xblProps);
        xblPayload.addProperty("RelyingParty", "http://auth.xboxlive.com");
        xblPayload.addProperty("TokenType", "JWT");

        JsonObject xblResp = postJson(XBL_URL, xblPayload);
        String xblToken = xblResp.get("Token").getAsString();
        String uhs = xblResp.getAsJsonObject("DisplayClaims")
                .getAsJsonArray("xui").get(0).getAsJsonObject()
                .get("uhs").getAsString();

        // 2. XSTS
        JsonArray userTokens = new JsonArray();
        userTokens.add(xblToken);
        JsonObject xstsProps = new JsonObject();
        xstsProps.addProperty("SandboxId", "RETAIL");
        xstsProps.add("UserTokens", userTokens);
        JsonObject xstsPayload = new JsonObject();
        xstsPayload.add("Properties", xstsProps);
        xstsPayload.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        xstsPayload.addProperty("TokenType", "JWT");

        JsonObject xstsResp = postJson(XSTS_URL, xstsPayload);
        String xstsToken = xstsResp.get("Token").getAsString();

        // 3. Minecraft Services Login
        JsonObject mcPayload = new JsonObject();
        mcPayload.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);
        JsonObject mcResp = postJson(MC_LOGIN_URL, mcPayload);
        String mcAccessToken = mcResp.get("access_token").getAsString();
        int expiresIn = mcResp.get("expires_in").getAsInt();

        // 4. Verify entitlement
        Request entReq = new Request.Builder()
                .url(MC_ENTITLEMENTS_URL)
                .addHeader("Authorization", "Bearer " + mcAccessToken)
                .get().build();
        try (Response entResp = http.newCall(entReq).execute()) {
            String raw = entResp.body() != null ? entResp.body().string() : "";
            if (!entResp.isSuccessful()) {
                throw new IOException("Entitlement verification failed: " + entResp.code());
            }
            JsonObject entObj = JsonParser.parseString(raw).getAsJsonObject();
            JsonArray items = entObj.getAsJsonArray("items");
            if (items == null || items.size() == 0) {
                throw new IOException("This Microsoft account does not own Minecraft: Java Edition.");
            }
        }

        // 5. Fetch Minecraft profile
        Request profReq = new Request.Builder()
                .url(MC_PROFILE_URL)
                .addHeader("Authorization", "Bearer " + mcAccessToken)
                .get().build();
        try (Response profResp = http.newCall(profReq).execute()) {
            String raw = profResp.body() != null ? profResp.body().string() : "";
            if (!profResp.isSuccessful()) {
                throw new IOException("Profile fetch failed: " + profResp.code());
            }
            JsonObject prof = JsonParser.parseString(raw).getAsJsonObject();
            MinecraftAccount acc = new MinecraftAccount();
            acc.uuid = prof.get("id").getAsString();
            acc.username = prof.get("name").getAsString();
            acc.accessToken = mcAccessToken;
            acc.refreshToken = msaRefresh;
            acc.expiresAtMs = System.currentTimeMillis() + (expiresIn * 1000L);
            acc.accountType = "msa";
            if (prof.has("skins") && prof.getAsJsonArray("skins").size() > 0) {
                acc.skinUrl = prof.getAsJsonArray("skins").get(0).getAsJsonObject().get("url").getAsString();
            }
            log.i("Auth", "Authenticated MSA account: " + acc.username);
            return acc;
        }
    }

    private JsonObject postJson(String url, JsonObject payload) throws IOException {
        Request req = new Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .post(RequestBody.create(payload.toString(), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String raw = resp.body() != null ? resp.body().string() : "";
            if (!resp.isSuccessful()) {
                throw new IOException("Auth endpoint " + url + " returned " + resp.code() + ": " + raw);
            }
            return JsonParser.parseString(raw).getAsJsonObject();
        }
    }
}
