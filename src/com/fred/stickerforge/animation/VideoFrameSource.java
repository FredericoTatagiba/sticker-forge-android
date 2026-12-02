package com.fred.stickerforge.animation;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import java.io.IOException;

final class VideoFrameSource implements FrameSource {
    private final MediaMetadataRetriever mmr = new MediaMetadataRetriever();
    private final int duration;

    VideoFrameSource(Context ctx, Uri uri) throws IOException {
        try {
            mmr.setDataSource(ctx, uri);
            String d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            duration = d == null ? 0 : Integer.parseInt(d);
        } catch (RuntimeException e) {
            mmr.release();
            throw new IOException("vídeo não suportado");
        }
        if (duration <= 0) { mmr.release(); throw new IOException("vídeo sem duração"); }
    }

    @Override public int durationMs() { return duration; }

    @Override public Bitmap frameAt(int timeMs) {
        return mmr.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST);
    }

    @Override public void close() { mmr.release(); }
}
