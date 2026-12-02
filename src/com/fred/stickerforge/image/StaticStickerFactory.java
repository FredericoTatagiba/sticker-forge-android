package com.fred.stickerforge.image;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.net.Uri;
import java.io.IOException;

public final class StaticStickerFactory implements StickerFactory {
    private final ContentResolver cr;
    private final StickerProcessor processor;

    public StaticStickerFactory(ContentResolver cr, StickerProcessor processor) {
        this.cr = cr; this.processor = processor;
    }

    @Override public Sticker create(Uri uri, BackgroundRemover remover, Progress progress) throws IOException {
        Bitmap s = processor.fit(processor.decode(cr, uri), remover, StickerProcessor.SIZE);
        return new Sticker(processor.toWebp(s), s);
    }
}
