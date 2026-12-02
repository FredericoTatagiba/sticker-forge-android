package com.fred.stickerforge.update;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Consulta o release mais recente no GitHub. Chamar fora da main thread. */
public final class UpdateChecker {
    private static final String API = "https://api.github.com/repos/%s/releases/latest";
    private static final String APK_NAME = "StickerForge.apk";
    private final String repo;

    public UpdateChecker(String repo) { this.repo = repo; }

    /** @return update disponível, ou null se já estiver na última versão. */
    public UpdateInfo check(String currentVersion) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(String.format(API, repo)).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        try {
            if (c.getResponseCode() == 404) return null; // ainda não há release
            if (c.getResponseCode() != 200) throw new IOException("GitHub respondeu " + c.getResponseCode());
            JSONObject o = new JSONObject(read(c.getInputStream()));
            Version latest = Version.parse(o.optString("tag_name"));
            Version current = Version.parse(currentVersion);
            if (latest == null || current == null || latest.compareTo(current) <= 0) return null;
            JSONArray assets = o.optJSONArray("assets");
            if (assets == null) return null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                if (APK_NAME.equals(a.optString("name")))
                    return new UpdateInfo(latest.toString(), a.getString("browser_download_url"), o.optString("body", ""));
            }
            return null; // release sem APK ainda (CI rodando)
        } catch (org.json.JSONException e) {
            throw new IOException("resposta inválida do GitHub");
        } finally { c.disconnect(); }
    }

    private static String read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally { in.close(); }
    }
}
