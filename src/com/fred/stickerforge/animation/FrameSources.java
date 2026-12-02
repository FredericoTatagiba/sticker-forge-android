package com.fred.stickerforge.animation;

import android.content.Context;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Factory: escolhe a FrameSource pelo tipo do arquivo. */
public final class FrameSources {
    private static final int MAX_GIF_BYTES = 30 * 1024 * 1024;
    private FrameSources() {}

    public static FrameSource open(Context ctx, Uri uri) throws IOException {
        String type = ctx.getContentResolver().getType(uri);
        if (type != null && type.startsWith("video/")) return new VideoFrameSource(ctx, uri);
        byte[] data = readAll(ctx, uri);
        if (isGif(data)) return new GifFrameSource(data);
        if (type == null || !type.startsWith("image/")) return new VideoFrameSource(ctx, uri);
        throw new IOException("use GIF ou vídeo em pacotes animados");
    }

    private static boolean isGif(byte[] d) {
        return d.length > 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F';
    }

    private static byte[] readAll(Context ctx, Uri uri) throws IOException {
        InputStream in = ctx.getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("não foi possível abrir o arquivo");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > MAX_GIF_BYTES) throw new IOException("arquivo grande demais");
            }
            return out.toByteArray();
        } finally { in.close(); }
    }
}
