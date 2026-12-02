package com.fred.stickerforge.update;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Baixa o APK e instala via PackageInstaller (API 21+), sem precisar de FileProvider.
 * O Android pede confirmação ao usuário; o resultado chega no InstallResultReceiver.
 */
public final class UpdateInstaller {
    public interface Progress { void onBytes(long done, long total); }

    private static final int FLAG_MUTABLE = 0x02000000; // PendingIntent.FLAG_MUTABLE (API 31)

    public void downloadAndInstall(Context ctx, UpdateInfo info, Progress p) throws IOException {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
            new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(ctx.getPackageName());
        int id = pi.createSession(params);
        PackageInstaller.Session session = pi.openSession(id);
        boolean committed = false;
        try {
            HttpURLConnection c = open(info.apkUrl);
            try {
                long total = c.getContentLength();
                InputStream in = c.getInputStream();
                OutputStream out = session.openWrite("base.apk", 0, total > 0 ? total : -1);
                try {
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (p != null) p.onBytes(done, total);
                    }
                    session.fsync(out);
                } finally { out.close(); in.close(); }
            } finally { c.disconnect(); }

            Intent result = new Intent(ctx, InstallResultReceiver.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? FLAG_MUTABLE : 0);
            PendingIntent pending = PendingIntent.getBroadcast(ctx, id, result, flags);
            session.commit(pending.getIntentSender());
            committed = true;
        } finally {
            if (!committed) session.abandon();
            session.close();
        }
    }

    /** Segue os redirects do GitHub (github.com -> objects.githubusercontent.com). */
    private static HttpURLConnection open(String url) throws IOException {
        for (int i = 0; i < 5; i++) {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) { url = c.getHeaderField("Location"); c.disconnect(); continue; }
            if (code != 200) { c.disconnect(); throw new IOException("download falhou (" + code + ")"); }
            return c;
        }
        throw new IOException("redirects demais");
    }
}
