package com.fred.stickerforge.image;

import android.graphics.Bitmap;

/**
 * Flood fill a partir das bordas: apaga pixels parecidos com a cor do fundo
 * e conectados à borda. Funciona bem com fundo liso; não é IA.
 * Imagens que já têm transparência passam direto.
 */
public final class EdgeColorBackgroundRemover implements BackgroundRemover {
    private final int tolerance;

    public EdgeColorBackgroundRemover(int tolerance) { this.tolerance = tolerance; }

    @Override public Bitmap apply(Bitmap src) {
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        if (hasTransparency(px)) return src;

        int bg = averageCorners(px, w, h);
        boolean[] seen = new boolean[w * h];
        int[] queue = new int[w * h];
        int head = 0, tail = 0;
        for (int x = 0; x < w; x++) { tail = seed(px, seen, queue, tail, x, bg); tail = seed(px, seen, queue, tail, (h - 1) * w + x, bg); }
        for (int y = 0; y < h; y++) { tail = seed(px, seen, queue, tail, y * w, bg); tail = seed(px, seen, queue, tail, y * w + w - 1, bg); }

        while (head < tail) {
            int i = queue[head++];
            px[i] = 0;
            int x = i % w, y = i / w;
            if (x > 0) tail = seed(px, seen, queue, tail, i - 1, bg);
            if (x < w - 1) tail = seed(px, seen, queue, tail, i + 1, bg);
            if (y > 0) tail = seed(px, seen, queue, tail, i - w, bg);
            if (y < h - 1) tail = seed(px, seen, queue, tail, i + w, bg);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    private int seed(int[] px, boolean[] seen, int[] q, int tail, int i, int bg) {
        if (seen[i]) return tail;
        seen[i] = true;
        if (distance(px[i], bg) > tolerance) return tail;
        q[tail] = i;
        return tail + 1;
    }

    private static boolean hasTransparency(int[] px) {
        for (int i = 0; i < px.length; i += 7) if ((px[i] >>> 24) < 250) return true;
        return false;
    }

    private static int averageCorners(int[] px, int w, int h) {
        int[] c = { px[0], px[w - 1], px[(h - 1) * w], px[h * w - 1] };
        int r = 0, g = 0, b = 0;
        for (int v : c) { r += (v >> 16) & 255; g += (v >> 8) & 255; b += v & 255; }
        return 0xFF000000 | ((r / 4) << 16) | ((g / 4) << 8) | (b / 4);
    }

    private static int distance(int a, int b) {
        int dr = ((a >> 16) & 255) - ((b >> 16) & 255);
        int dg = ((a >> 8) & 255) - ((b >> 8) & 255);
        int db = (a & 255) - (b & 255);
        return (int) Math.sqrt(dr * dr + dg * dg + db * db);
    }
}
