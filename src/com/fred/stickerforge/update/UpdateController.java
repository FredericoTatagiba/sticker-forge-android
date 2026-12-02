package com.fred.stickerforge.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;
import java.io.IOException;

/** Facade: verificação periódica + diálogo + download/instalação. */
@SuppressWarnings("deprecation")
public final class UpdateController {
    public static final String REPO = "FredericoTatagiba/sticker-forge-android";
    private static final long INTERVAL_MS = 6 * 60 * 60 * 1000L;
    private static final String PREFS = "updates", LAST = "last_check";

    private final Activity activity;
    private final UpdateChecker checker = new UpdateChecker(REPO);
    private final UpdateInstaller installer = new UpdateInstaller();

    public UpdateController(Activity activity) { this.activity = activity; }

    /** @param manual true = ignora o intervalo e avisa quando já está atualizado. */
    public void check(final boolean manual) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS, 0);
        if (!manual && System.currentTimeMillis() - prefs.getLong(LAST, 0) < INTERVAL_MS) return;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final UpdateInfo info = checker.check(currentVersion());
                    prefs.edit().putLong(LAST, System.currentTimeMillis()).apply();
                    ui(new Runnable() { @Override public void run() {
                        if (info != null) offer(info);
                        else if (manual) toast("Você já está na versão mais recente (" + currentVersion() + ").");
                    } });
                } catch (final IOException e) {
                    if (manual) ui(new Runnable() { @Override public void run() { toast("Sem conexão com o GitHub: " + e.getMessage()); } });
                }
            }
        }).start();
    }

    private void offer(final UpdateInfo info) {
        if (activity.isFinishing()) return;
        String notes = info.notes.length() > 600 ? info.notes.substring(0, 600) + "…" : info.notes;
        new AlertDialog.Builder(activity)
            .setTitle("Nova versão " + info.version)
            .setMessage((notes.isEmpty() ? "" : notes + "\n\n") + "Você está na " + currentVersion() + ". Atualizar agora?")
            .setNegativeButton("Depois", null)
            .setPositiveButton("Atualizar", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { install(info); }
            }).show();
    }

    private void install(final UpdateInfo info) {
        if (!canInstall()) {
            toast("Permita instalar apps do Sticker Forge e toque em Atualizar de novo.");
            activity.startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES",
                Uri.parse("package:" + activity.getPackageName())));
            return;
        }
        final ProgressDialog dlg = new ProgressDialog(activity);
        dlg.setTitle("Baixando " + info.version);
        dlg.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        dlg.setMax(100);
        dlg.setCancelable(false);
        dlg.show();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    installer.downloadAndInstall(activity, info, new UpdateInstaller.Progress() {
                        @Override public void onBytes(final long done, final long total) {
                            if (total > 0) ui(new Runnable() { @Override public void run() { dlg.setProgress((int) (done * 100 / total)); } });
                        }
                    });
                    ui(new Runnable() { @Override public void run() { dlg.dismiss(); } });
                } catch (final IOException e) {
                    ui(new Runnable() { @Override public void run() { dlg.dismiss(); toast("Falha no download: " + e.getMessage()); } });
                }
            }
        }).start();
    }

    /** PackageManager.canRequestPackageInstalls() existe só na API 26+ (via reflexão: compilamos com a 23). */
    private boolean canInstall() {
        if (Build.VERSION.SDK_INT < 26) return true;
        try {
            return (Boolean) activity.getPackageManager().getClass()
                .getMethod("canRequestPackageInstalls").invoke(activity.getPackageManager());
        } catch (Exception e) { return true; }
    }

    private String currentVersion() {
        try { return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName; }
        catch (Exception e) { return "0.0.0"; }
    }

    private void ui(Runnable r) { if (!activity.isFinishing()) activity.runOnUiThread(r); }
    private void toast(String s) { Toast.makeText(activity, s, Toast.LENGTH_LONG).show(); }
}
