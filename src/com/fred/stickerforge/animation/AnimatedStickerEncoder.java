package com.fred.stickerforge.animation;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import com.fred.stickerforge.image.BackgroundRemover;
import com.fred.stickerforge.image.StickerProcessor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Converte uma FrameSource em figurinha animada <= 500 KB.
 * 1) Extrai os quadros uma vez (10 fps, até 10 s), já em 512x512, guardados como WebP q90.
 * 2) Percorre uma cadeia de tentativas (menos qualidade -> menos fps -> menos duração)
 *    até o arquivo caber no limite.
 */
public final class AnimatedStickerEncoder {
    public static final int MAX_BYTES = 500 * 1024;
    public static final int MAX_DURATION_MS = 10_000;
    private static final int BASE_FPS = 10, CACHE_QUALITY = 90;

    /** Uma tentativa: pula quadros (stride), qualidade e fração da duração. */
    private static final class Attempt {
        final int stride, quality; final float durationFraction;
        Attempt(int s, int q, float d) { stride = s; quality = q; durationFraction = d; }
    }
    private static final Attempt[] CHAIN = {
        new Attempt(1, 90, 1f), new Attempt(1, 70, 1f), new Attempt(1, 50, 1f),
        new Attempt(2, 60, 1f), new Attempt(2, 40, 1f), new Attempt(3, 35, 1f),
        new Attempt(3, 25, 1f), new Attempt(4, 20, 1f), new Attempt(4, 20, .6f),
        new Attempt(5, 15, .4f)
    };

    public interface Progress { void onFrame(int done, int total); }

    private final StickerProcessor processor;

    public AnimatedStickerEncoder(StickerProcessor processor) { this.processor = processor; }

    public static final class Result {
        public final byte[] webp; public final Bitmap firstFrame;
        Result(byte[] w, Bitmap f) { webp = w; firstFrame = f; }
    }

    public Result encode(FrameSource src, BackgroundRemover remover, Progress p) throws IOException {
        int duration = Math.min(src.durationMs(), MAX_DURATION_MS);
        int step = 1000 / BASE_FPS;
        int total = Math.max(1, duration / step);
        List<byte[]> cache = new ArrayList<byte[]>(total);
        Bitmap first = null;
        for (int i = 0; i < total; i++) {
            Bitmap raw = src.frameAt(i * step);
            if (raw == null) continue;
            Bitmap fitted = processor.fit(raw, remover, StickerProcessor.SIZE);
            if (first == null) first = fitted;
            cache.add(compress(fitted, CACHE_QUALITY));
            if (p != null) p.onFrame(i + 1, total);
        }
        if (cache.isEmpty() || first == null) throw new IOException("nenhum quadro lido");
        if (cache.size() == 1) throw new IOException("arquivo tem só 1 quadro; use um pacote estático");

        for (Attempt a : CHAIN) {
            byte[] out = tryAttempt(cache, a, step);
            if (out.length <= MAX_BYTES) return new Result(out, first);
        }
        throw new IOException("não coube em 500 KB mesmo reduzindo; use um trecho mais curto");
    }

    private byte[] tryAttempt(List<byte[]> cache, Attempt a, int step) throws IOException {
        int count = Math.max(2, Math.round(cache.size() * a.durationFraction));
        AnimatedWebpBuilder b = new AnimatedWebpBuilder(StickerProcessor.SIZE, StickerProcessor.SIZE);
        for (int i = 0; i < count; i += a.stride) {
            byte[] frame = cache.get(i);
            if (a.quality != CACHE_QUALITY) {
                Bitmap bmp = BitmapFactory.decodeByteArray(frame, 0, frame.length);
                frame = compress(bmp, a.quality);
                bmp.recycle();
            }
            b.addFrame(frame, step * a.stride);
        }
        return b.build();
    }

    @SuppressWarnings("deprecation")
    private static byte[] compress(Bitmap b, int quality) {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.WEBP, quality, bo);
        return bo.toByteArray();
    }
}
