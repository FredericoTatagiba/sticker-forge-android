package com.fred.stickerforge.image;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.StickerPack;
import java.io.IOException;
import java.util.List;

/** Caso de uso: imagens -> figurinhas no pacote. Mantém a Activity só com UI. */
public final class StickerImporter {
    public interface Listener {
        void onProgress(int done, int total);
        void onFinished(int added, List<String> errors);
    }

    private final PackRepository repo;
    private final StickerProcessor processor;

    public StickerImporter(PackRepository repo, StickerProcessor processor) {
        this.repo = repo; this.processor = processor;
    }

    /** Roda em thread de fundo; o Listener é chamado nessa mesma thread. */
    public void importAll(ContentResolver cr, StickerPack pack, List<Uri> uris,
                          BackgroundRemover remover, List<String> errors, Listener l) {
        int added = 0;
        for (int i = 0; i < uris.size(); i++) {
            if (pack.isFull()) { errors.add("Limite de " + StickerPack.MAX + " figurinhas atingido."); break; }
            try {
                Bitmap sticker = processor.fit(processor.decode(cr, uris.get(i)), remover, StickerProcessor.SIZE);
                repo.addSticker(pack, processor.toWebp(sticker));
                if (!repo.file(pack.id, StickerPack.TRAY).exists()) repo.setTray(pack, processor.toTrayPng(sticker));
                added++;
            } catch (IOException | RuntimeException e) {
                errors.add("Imagem " + (i + 1) + ": " + e.getMessage());
            }
            l.onProgress(i + 1, uris.size());
        }
        l.onFinished(added, errors);
    }

    public void useAsTray(StickerPack pack, String stickerFile) throws IOException {
        Bitmap b = BitmapFactory.decodeFile(repo.file(pack.id, stickerFile).getPath());
        if (b == null) throw new IOException("não foi possível ler a figurinha");
        repo.setTray(pack, processor.toTrayPng(b));
    }
}
