package com.fred.stickerforge.image;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.StickerPack;
import java.io.IOException;
import java.util.List;

/** Caso de uso: arquivos -> figurinhas no pacote. A estratégia (estática/animada) vem de fora. */
public final class StickerImporter {
    public interface Listener {
        /** @param item índice do arquivo (1..total); @param fraction progresso dentro do arquivo (0..1) */
        void onProgress(int item, int total, float fraction);
        void onFinished(int added, List<String> errors);
    }

    private final PackRepository repo;
    private final StickerProcessor processor;

    public StickerImporter(PackRepository repo, StickerProcessor processor) {
        this.repo = repo; this.processor = processor;
    }

    /** Roda em thread de fundo; o Listener é chamado nessa mesma thread. */
    public void importAll(StickerPack pack, StickerFactory factory, List<Uri> uris,
                          BackgroundRemover remover, List<String> errors, final Listener l) {
        int added = 0;
        final int total = uris.size();
        for (int i = 0; i < total; i++) {
            if (pack.isFull()) { errors.add("Limite de " + StickerPack.MAX + " figurinhas atingido."); break; }
            final int item = i + 1;
            l.onProgress(item, total, 0f);
            try {
                StickerFactory.Sticker s = factory.create(uris.get(i), remover, new StickerFactory.Progress() {
                    @Override public void onStep(int done, int steps) { l.onProgress(item, total, (float) done / steps); }
                });
                repo.addSticker(pack, s.data);
                if (!repo.file(pack.id, StickerPack.TRAY).exists()) repo.setTray(pack, processor.toTrayPng(s.preview));
                added++;
            } catch (IOException | RuntimeException e) {
                errors.add("Arquivo " + item + ": " + e.getMessage());
            } catch (OutOfMemoryError e) {
                errors.add("Arquivo " + item + ": memória insuficiente (tente um trecho menor)");
            }
        }
        l.onFinished(added, errors);
    }

    /** Usa o 1º quadro da figurinha como ícone (o ícone do WhatsApp é sempre estático). */
    public void useAsTray(StickerPack pack, String stickerFile) throws IOException {
        Bitmap b = BitmapFactory.decodeFile(repo.file(pack.id, stickerFile).getPath());
        if (b == null) throw new IOException("não foi possível ler a figurinha");
        repo.setTray(pack, processor.toTrayPng(b));
    }
}
