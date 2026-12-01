package com.fred.stickerforge.whatsapp;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import com.fred.stickerforge.data.StickerPack;

/** Facade: esconde o protocolo de Intent do WhatsApp da UI. */
public final class WhatsAppPublisher {
    public static final int REQUEST_CODE = 200;
    private static final String ACTION = "com.whatsapp.intent.action.ENABLE_STICKER_PACK";
    private static final String[] PACKAGES = { "com.whatsapp", "com.whatsapp.w4b" };

    /** @return mensagem de erro, ou null se o WhatsApp foi aberto. */
    public String publish(Activity a, StickerPack pack, boolean hasTray) {
        if (!pack.isPublishable())
            return "O pacote precisa ter de " + StickerPack.MIN + " a " + StickerPack.MAX + " figurinhas (tem " + pack.stickers.size() + ").";
        if (!hasTray) return "Pacote sem ícone.";
        Intent i = new Intent(ACTION);
        i.putExtra("sticker_pack_id", pack.id);
        i.putExtra("sticker_pack_authority", StickerContentProvider.AUTHORITY);
        i.putExtra("sticker_pack_name", pack.name);
        for (String pkg : PACKAGES) {
            if (installed(a, pkg)) { i.setPackage(pkg); break; }
        }
        try {
            a.startActivityForResult(i, REQUEST_CODE);
            return null;
        } catch (ActivityNotFoundException e) {
            return "WhatsApp não encontrado neste aparelho.";
        }
    }

    /** Lê o motivo da recusa que o WhatsApp devolve. */
    public String readResult(int resultCode, Intent data) {
        if (resultCode == Activity.RESULT_OK) return "Pacote enviado ao WhatsApp!";
        if (data != null && data.getStringExtra("validation_error") != null)
            return "WhatsApp recusou: " + data.getStringExtra("validation_error");
        return null;
    }

    private static boolean installed(Activity a, String pkg) {
        try { a.getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }
}
