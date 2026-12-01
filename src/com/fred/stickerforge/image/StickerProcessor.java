package com.fred.stickerforge.image;

import android.content.ContentResolver;
import android.graphics.*;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Port da função make_stickers.py: recorta bordas vazias, centraliza em 512x512
 * com margem de 8px e comprime em WebP até caber em 100 KB.
 */
public final class StickerProcessor {
    public static final int SIZE = 512, TRAY = 96, MARGIN = 8;
    public static final int MAX_BYTES = 100 * 1024, TRAY_MAX_BYTES = 50 * 1024;
    private static final int DECODE_MAX = 1024;

    public Bitmap decode(ContentResolver cr, Uri uri) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = cr.openInputStream(uri);
        try { BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= DECODE_MAX) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        in = cr.openInputStream(uri);
        try {
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            if (b == null) throw new IOException("formato não suportado");
            return b;
        } finally { if (in != null) in.close(); }
    }

    public Bitmap fit(Bitmap src, BackgroundRemover remover, int size) {
        Bitmap img = crop(remover.apply(src.copy(Bitmap.Config.ARGB_8888, true)));
        int box = size - 2 * (size >= SIZE ? MARGIN : 2);
        float scale = Math.min((float) box / img.getWidth(), (float) box / img.getHeight());
        int w = Math.max(1, Math.round(img.getWidth() * scale));
        int h = Math.max(1, Math.round(img.getHeight() * scale));
        Bitmap canvasBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(canvasBmp);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        int l = (size - w) / 2, t = (size - h) / 2;
        c.drawBitmap(img, null, new Rect(l, t, l + w, t + h), p);
        return canvasBmp;
    }

    @SuppressWarnings("deprecation")
    public byte[] toWebp(Bitmap sticker) throws IOException {
        for (int q = 90; q >= 10; q -= 10) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            sticker.compress(Bitmap.CompressFormat.WEBP, q, bo);
            if (bo.size() <= MAX_BYTES) return bo.toByteArray();
        }
        throw new IOException("não coube em 100 KB");
    }

    public byte[] toTrayPng(Bitmap sticker) throws IOException {
        Bitmap tray = Bitmap.createScaledBitmap(sticker, TRAY, TRAY, true);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        tray.compress(Bitmap.CompressFormat.PNG, 100, bo);
        if (bo.size() > TRAY_MAX_BYTES) throw new IOException("ícone acima de 50 KB");
        return bo.toByteArray();
    }

    /** Equivalente ao getbbox() do Pillow: corta bordas totalmente transparentes. */
    private static Bitmap crop(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if ((px[y * w + x] >>> 24) > 8) {
                if (x < minX) minX = x; if (x > maxX) maxX = x;
                if (y < minY) minY = y; if (y > maxY) maxY = y;
            }
        }
        if (maxX < 0) return b;
        return Bitmap.createBitmap(b, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
}
