package com.fred.stickerforge.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.*;
import com.fred.stickerforge.R;
import com.fred.stickerforge.animation.AnimatedStickerEncoder;
import com.fred.stickerforge.animation.AnimatedStickerFactory;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.ServiceLocator;
import com.fred.stickerforge.data.StickerPack;
import com.fred.stickerforge.image.*;
import com.fred.stickerforge.whatsapp.WhatsAppPublisher;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class PackActivity extends Activity {
    public static final String EXTRA_ID = "pack_id";
    private static final int PICK = 100;

    private PackRepository repo;
    private StickerImporter importer;
    private StickerFactory factory;
    private final WhatsAppPublisher publisher = new WhatsAppPublisher();
    private StickerPack pack;
    private StickerGridAdapter adapter;
    private ProgressBar progress;
    private CheckBox chkBg;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_pack);
        repo = ServiceLocator.repository(this);
        StickerProcessor processor = new StickerProcessor();
        importer = new StickerImporter(repo, processor);
        pack = repo.get(getIntent().getStringExtra(EXTRA_ID));
        if (pack == null) { finish(); return; }
        factory = pack.animated
            ? new AnimatedStickerFactory(this, new AnimatedStickerEncoder(processor))
            : new StaticStickerFactory(getContentResolver(), processor);
        if (pack.animated) ((Button) findViewById(R.id.btnAdd)).setText("Adicionar GIF / vídeo");
        progress = (ProgressBar) findViewById(R.id.progress);
        chkBg = (CheckBox) findViewById(R.id.chkBg);
        status = (TextView) findViewById(R.id.status);
        adapter = new StickerGridAdapter(repo, pack);
        GridView grid = (GridView) findViewById(R.id.grid);
        grid.setAdapter(adapter);
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> av, View v, int pos, long id) {
                stickerOptions(adapter.getItem(pos));
                return true;
            }
        });
        findViewById(R.id.btnAdd).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickImages(); }
        });
        findViewById(R.id.btnWhats).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String err = publisher.publish(PackActivity.this, pack, repo.file(pack.id, StickerPack.TRAY).exists());
                if (err != null) toast(err);
            }
        });
        refresh();
    }

    private void refresh() {
        setTitle(pack.name);
        ((TextView) findViewById(R.id.info)).setText("Autor: " + pack.publisher + " • "
            + pack.stickers.size() + "/" + StickerPack.MAX + " figurinhas (mínimo " + StickerPack.MIN + ")"
            + (pack.animated ? "\nAnimado: até 10 s por figurinha. A qualidade é reduzida até caber em 500 KB." : ""));
        adapter.setPack(pack);
    }

    private void pickImages() {
        if (pack.isFull()) { toast("Pacote cheio (30). Crie outro pacote."); return; }
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        if (pack.animated) {
            i.setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, new String[]{ "image/gif", "video/*" });
        } else {
            i.setType("image/*");
        }
        startActivityForResult(Intent.createChooser(i, pack.animated ? "Escolha GIFs ou vídeos" : "Escolha as imagens"), PICK);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == WhatsAppPublisher.REQUEST_CODE) {
            String msg = publisher.readResult(res, data);
            if (msg != null) toast(msg);
            return;
        }
        if (req != PICK || res != RESULT_OK || data == null) return;
        List<Uri> uris = new ArrayList<Uri>();
        ClipData clip = data.getClipData();
        if (clip != null) for (int k = 0; k < clip.getItemCount(); k++) uris.add(clip.getItemAt(k).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        if (!uris.isEmpty()) runImport(uris);
    }

    private void runImport(final List<Uri> uris) {
        final BackgroundRemover remover = chkBg.isChecked()
            ? new EdgeColorBackgroundRemover(48) : new NoBackgroundRemover();
        setBusy(true, uris.size());
        new Thread(new Runnable() {
            @Override public void run() {
                importer.importAll(pack, factory, uris, remover, new ArrayList<String>(),
                    new StickerImporter.Listener() {
                        @Override public void onProgress(final int item, final int total, final float fraction) {
                            runOnUiThread(new Runnable() { @Override public void run() {
                                progress.setProgress((int) (((item - 1) + fraction) * 100));
                                status.setText("Processando " + item + " de " + total + "…");
                            } });
                        }
                        @Override public void onFinished(final int added, final List<String> errors) {
                            runOnUiThread(new Runnable() { @Override public void run() {
                                setBusy(false, 0);
                                refresh();
                                String msg = added + " figurinha(s) adicionada(s).";
                                if (!errors.isEmpty()) msg += "\n" + errors.get(0) + (errors.size() > 1 ? " (+" + (errors.size() - 1) + ")" : "");
                                toast(msg);
                            } });
                        }
                    });
            }
        }).start();
    }

    private void setBusy(boolean busy, int max) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        progress.setMax(Math.max(1, max) * 100);
        status.setVisibility(busy ? View.VISIBLE : View.GONE);
        progress.setProgress(0);
        findViewById(R.id.btnAdd).setEnabled(!busy);
        findViewById(R.id.btnWhats).setEnabled(!busy);
        findViewById(R.id.grid).setEnabled(!busy);
        chkBg.setEnabled(!busy);
    }

    private void stickerOptions(final String file) {
        new AlertDialog.Builder(this).setItems(new String[]{ "Usar como ícone do pacote", "Remover figurinha" },
            new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int which) {
                    try {
                        if (which == 0) { importer.useAsTray(pack, file); toast("Ícone atualizado."); }
                        else repo.removeSticker(pack, file);
                        refresh();
                    } catch (IOException e) { toast(e.getMessage()); }
                }
            }).show();
    }

    @Override public boolean onCreateOptionsMenu(Menu m) {
        m.add("Excluir pacote");
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        new AlertDialog.Builder(this).setMessage("Excluir \"" + pack.name + "\"? Não dá para desfazer.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { repo.delete(pack.id); finish(); }
            }).show();
        return true;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
