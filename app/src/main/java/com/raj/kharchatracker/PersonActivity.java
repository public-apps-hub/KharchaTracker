package com.raj.kharchatracker;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;

import com.raj.kharchatracker.core.Ledger;
import com.raj.kharchatracker.core.Udhaar;

import java.util.List;
import java.util.Map;

public class PersonActivity extends LockedActivity {
    public static final String EXTRA_PERSON = "person";

    private Db db;
    private String person;
    private UdhaarAdapter adapter;
    private ListView list;
    private TextView empty;
    private TextView net;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_person);
        db = new Db(this);
        person = getIntent().getStringExtra(EXTRA_PERSON);
        if (person == null || person.isEmpty()) {
            finish();
            return;
        }
        TextView name = findViewById(R.id.personName);
        name.setText(person);
        net = findViewById(R.id.personNet);
        list = findViewById(R.id.historyList);
        empty = findViewById(R.id.historyEmpty);
        adapter = new UdhaarAdapter(this);
        list.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.fab).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Dialogs.udhaarDialog(PersonActivity.this, db, person, new Dialogs.OnSaved() {
                    @Override public void saved() { load(); }
                });
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int pos, long id) {
                final Udhaar u = adapter.getItem(pos);
                new AlertDialog.Builder(PersonActivity.this, R.style.DialogTheme)
                        .setTitle("Delete this entry?")
                        .setMessage(u.note.isEmpty() ? "Udhaar entry" : u.note)
                        .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                db.deleteUdhaar(u.id);
                                load();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            }
        });
        load();
    }

    private void load() {
        List<Udhaar> rows = db.udhaarFor(person);
        adapter.setData(rows);
        empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        Map<String, Map<String, Long>> nets = Ledger.personNets(rows);
        Map<String, Long> mine = nets.get(person);
        net.setText(Ledger.netText(mine));
    }
}
