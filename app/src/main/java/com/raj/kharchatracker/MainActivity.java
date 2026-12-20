package com.raj.kharchatracker;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.raj.kharchatracker.core.Entry;
import com.raj.kharchatracker.core.Ledger;
import com.raj.kharchatracker.core.Money;
import com.raj.kharchatracker.core.StatementBuilder;
import com.raj.kharchatracker.core.StatementLine;
import com.raj.kharchatracker.core.Udhaar;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends LockedActivity {
    private static final int REQ_PDF = 11;
    private static final int MENU_EXPORT = 1;
    private static final int MENU_ABOUT = 2;

    private Db db;
    private int tab = 0;
    private List<Entry> entries = new ArrayList<>();
    private List<Udhaar> udhaar = new ArrayList<>();
    private List<StatementLine> pending;

    private LinearLayout summaryBox;
    private TextView headerSub;
    private TextView tabKharcha;
    private TextView tabUdhaar;
    private TextView fab;
    private TextView udhaarSummary;
    private TextView entriesEmpty;
    private TextView personsEmpty;
    private ListView entriesList;
    private ListView personsList;
    private LinearLayout kharchaView;
    private LinearLayout udhaarView;
    private EntriesAdapter entriesAdapter;
    private PersonsAdapter personsAdapter;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = new Db(this);
        bind();
        wire();
        load();
        setTab(0);
    }

    private void bind() {
        summaryBox = findViewById(R.id.summaryBox);
        headerSub = findViewById(R.id.headerSub);
        tabKharcha = findViewById(R.id.tabKharcha);
        tabUdhaar = findViewById(R.id.tabUdhaar);
        fab = findViewById(R.id.fab);
        udhaarSummary = findViewById(R.id.udhaarSummary);
        entriesEmpty = findViewById(R.id.entriesEmpty);
        personsEmpty = findViewById(R.id.personsEmpty);
        entriesList = findViewById(R.id.entriesList);
        personsList = findViewById(R.id.personsList);
        kharchaView = findViewById(R.id.kharchaView);
        udhaarView = findViewById(R.id.udhaarView);
        entriesAdapter = new EntriesAdapter(this);
        personsAdapter = new PersonsAdapter(this);
        entriesList.setAdapter(entriesAdapter);
        personsList.setAdapter(personsAdapter);
    }

    private void wire() {
        tabKharcha.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setTab(0); }
        });
        tabUdhaar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setTab(1); }
        });
        fab.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (tab == 0) {
                    Dialogs.entryDialog(MainActivity.this, db, new Dialogs.OnSaved() {
                        @Override public void saved() { load(); }
                    });
                } else {
                    Dialogs.udhaarDialog(MainActivity.this, db, null, new Dialogs.OnSaved() {
                        @Override public void saved() { load(); }
                    });
                }
            }
        });
        entriesList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int pos, long id) {
                final Entry e = entriesAdapter.getItem(pos);
                confirmDelete("Delete this entry?",
                        e.note.isEmpty() ? "Kharcha" : e.note,
                        new Runnable() {
                            @Override public void run() { db.deleteEntry(e.id); load(); }
                        });
                return true;
            }
        });
        personsList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                Intent i = new Intent(MainActivity.this, PersonActivity.class);
                i.putExtra(PersonActivity.EXTRA_PERSON, personsAdapter.getItem(pos));
                startActivity(i);
            }
        });
        findViewById(R.id.btnMenu).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openMenu(v); }
        });
    }

    private void openMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, MENU_EXPORT, 0, "Export PDF statement");
        pm.getMenu().add(0, MENU_ABOUT, 1, "About KharchaTracker");
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(MenuItem item) {
                if (item.getItemId() == MENU_EXPORT) { exportPdf(); return true; }
                if (item.getItemId() == MENU_ABOUT) { showAbout(); return true; }
                return false;
            }
        });
        pm.show();
    }

    private void setTab(int which) {
        tab = which;
        kharchaView.setVisibility(which == 0 ? View.VISIBLE : View.GONE);
        udhaarView.setVisibility(which == 1 ? View.VISIBLE : View.GONE);
        tabKharcha.setBackgroundResource(which == 0 ? R.drawable.bg_tab_on : R.drawable.bg_tab_off);
        tabKharcha.setTextColor(getResources().getColor(which == 0 ? R.color.primary : R.color.card));
        tabUdhaar.setBackgroundResource(which == 1 ? R.drawable.bg_tab_on : R.drawable.bg_tab_off);
        tabUdhaar.setTextColor(getResources().getColor(which == 1 ? R.color.primary : R.color.card));
    }

    private void load() {
        entries = db.entries();
        udhaar = db.udhaar();
        entriesAdapter.setData(entries);
        Map<String, Map<String, Long>> nets = Ledger.personNets(udhaar);
        personsAdapter.setData(nets);
        headerSub.setText(entries.size() + " entries  |  " + nets.size() + " people in udhaar");
        entriesEmpty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        personsEmpty.setVisibility(udhaar.isEmpty() ? View.VISIBLE : View.GONE);
        renderSummary();
        renderUdhaarSummary();
    }

    private void renderSummary() {
        summaryBox.removeAllViews();
        Map<String, Ledger.Totals> totals = Ledger.totalsByCurrency(entries);
        if (totals.isEmpty()) {
            TextView hint = text("Add your kharche (expenses) and kamai (income). Totals stay separate for every currency.",
                    13, R.color.muted, false);
            hint.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 8));
            summaryBox.addView(hint);
            return;
        }
        for (Map.Entry<String, Ledger.Totals> e : totals.entrySet()) {
            summaryBox.addView(currencyCard(e.getKey(), e.getValue()));
        }
    }

    private View currencyCard(String code, Ledger.Totals t) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView codeTv = text(code, 13, R.color.muted, true);
        top.addView(codeTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView bal = text("Balance  " + Money.format(t.balance(), code), 17,
                t.balance() < 0 ? R.color.expense : R.color.text, true);
        top.addView(bal);
        card.addView(top);

        TextView io = text("In  " + Money.format(t.income, code) + "      Out  " + Money.format(t.expense, code),
                12, R.color.muted, false);
        io.setPadding(0, Ui.dp(this, 4), 0, 0);
        card.addView(io);
        return card;
    }

    private void renderUdhaarSummary() {
        Map<String, Long> net = Ledger.netAll(udhaar);
        if (net.isEmpty()) {
            udhaarSummary.setText("Track money you give to people or take from them. "
                    + "Every person gets a running net balance here.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> e : net.entrySet()) {
            if (sb.length() > 0) sb.append("\n");
            long v = e.getValue();
            if (v > 0) sb.append("People owe you  ").append(Money.withCode(v, e.getKey()));
            else if (v < 0) sb.append("You owe  ").append(Money.withCode(-v, e.getKey()));
            else sb.append("All settled  ").append(e.getKey());
        }
        udhaarSummary.setText(sb.toString());
    }

    private void confirmDelete(String title, String message, final Runnable onYes) {
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { onYes.run(); }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void exportPdf() {
        pending = StatementBuilder.build(entries, udhaar, Dialogs.displayDay(Dialogs.todayIso()));
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/pdf");
        i.putExtra(Intent.EXTRA_TITLE, "KharchaTracker-" + Dialogs.todayIso() + ".pdf");
        try {
            startActivityForResult(i, REQ_PDF);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "This phone has no file picker to save the PDF", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PDF) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (pending == null) {
            pending = StatementBuilder.build(entries, udhaar, Dialogs.displayDay(Dialogs.todayIso()));
        }
        try {
            OutputStream os = getContentResolver().openOutputStream(uri);
            if (os == null) throw new java.io.IOException("Could not open the file");
            try {
                PdfWriter.write(pending, os);
            } finally {
                os.close();
            }
            Toast.makeText(this, "PDF saved", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not save the PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showAbout() {
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle("KharchaTracker 1.0")
                .setMessage("Kharche, kamai and udhaar khata in one place.\n\n"
                        + "- Every currency gets its own total\n"
                        + "- PDF statement: every entry on its own line, udhaar netted person by person\n"
                        + "- Locks with your phone's own lock (fingerprint, face, PIN, pattern)\n\n"
                        + "All data stays on this phone. The app has no internet permission and no account.")
                .setPositiveButton("Close", null)
                .show();
    }

    private TextView text(String s, float size, int colorRes, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(getResources().getColor(colorRes));
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }
}
