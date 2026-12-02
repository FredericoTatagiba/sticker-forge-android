package com.fred.stickerforge.animation;

import android.content.Context;
import android.net.Uri;
import com.fred.stickerforge.image.BackgroundRemover;
import com.fred.stickerforge.image.StickerFactory;
import java.io.IOException;

public final class AnimatedStickerFactory implements StickerFactory {
    private final Context ctx;
    private final AnimatedStickerEncoder encoder;

    public AnimatedStickerFactory(Context ctx, AnimatedStickerEncoder encoder) {
        this.ctx = ctx.getApplicationContext(); this.encoder = encoder;
    }

    @Override public Sticker create(Uri uri, BackgroundRemover remover, final Progress progress) throws IOException {
        FrameSource src = FrameSources.open(ctx, uri);
        try {
            AnimatedStickerEncoder.Result r = encoder.encode(src, remover, new AnimatedStickerEncoder.Progress() {
                @Override public void onFrame(int done, int total) { if (progress != null) progress.onStep(done, total); }
            });
            return new Sticker(r.webp, r.firstFrame);
        } finally { src.close(); }
    }
}
