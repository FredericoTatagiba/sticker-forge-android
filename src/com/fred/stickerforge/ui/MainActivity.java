package com.fred.stickerforge.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;
import com.fred.stickerforge.R;
import com.fred.stickerforge.data.PackRepository;
import com.fred.stickerforge.data.ServiceLocator;
import com.fred.stickerforge.data.StickerPack;
import com.fred.stickerforge.update.UpdateController;
import android.view.Menu;
import android.view.MenuItem;
import java.io.IOException;
import java.util.List;

public final class MainActivity extends Activity {
    private PackRepository repo;
    private PackListAdapter adapter;
    private UpdateController updates;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        repo = ServiceLocator.repository(this);
        adapter = new PackListAdapter(repo);
        ListView list = (ListView) findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> av, View v, int pos, long id) {
                open(adapter.getItem(pos));
            }
        });
        findViewById(R.id.btnNew).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { askNewPack(); }
        });
        updates = new UpdateController(this);
        updates.check(false);
    }

    @Override protected void onResume() {
        super.onResume();
        List<StickerPack> packs = repo.list();
        adapter.setItems(packs);
        findViewById(R.id.empty).setVisibility(packs.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override public boolean onCreateOptionsMenu(Menu m) {
        m.add("Verificar atualizações");
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        updates.check(true);
        return true;
    }

    private void askNewPack() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad / 2, pad, 0);
        final EditText name = new EditText(this);
        name.setHint("Nome do pacote");
        final EditText author = new EditText(this);
        author.setHint("Autor");
        author.setText("Fred");
        final CheckBox animated = new CheckBox(this);
        animated.setText("Pacote animado (GIF / vídeo)");
        form.addView(name);
        form.addView(author);
        form.addView(animated);
        new AlertDialog.Builder(this).setTitle("Novo pacote").setView(form)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    String n = name.getText().toString().trim();
                    String a = author.getText().toString().trim();
                    if (n.isEmpty()) n = "Meu pacote";
                    if (a.isEmpty()) a = "Sticker Forge";
                    try { open(repo.create(cut(n), cut(a), animated.isChecked())); }
                    catch (IOException e) { Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
                }
            }).show();
    }

    private static String cut(String s) { return s.length() > 128 ? s.substring(0, 128) : s; }

    private void open(StickerPack p) {
        startActivity(new Intent(this, PackActivity.class).putExtra(PackActivity.EXTRA_ID, p.id));
    }
}
