package com.raj.kharchatracker;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.raj.kharchatracker.core.Entry;
import com.raj.kharchatracker.core.Ledger;
import com.raj.kharchatracker.core.Money;
import com.raj.kharchatracker.core.Udhaar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class EntriesAdapter extends BaseAdapter {
    private final Context ctx;
    private final List<Entry> data = new ArrayList<>();

    EntriesAdapter(Context ctx) { this.ctx = ctx; }

    void setData(List<Entry> items) {
        data.clear();
        if (items != null) data.addAll(items);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return data.size(); }
    @Override public Entry getItem(int i) { return data.get(i); }
    @Override public long getItemId(int i) { return data.get(i).id; }

    @Override public View getView(int pos, View convert, ViewGroup parent) {
        View v = convert;
        if (v == null) v = LayoutInflater.from(ctx).inflate(R.layout.row_entry, parent, false);
        Entry e = data.get(pos);
        TextView note = v.findViewById(R.id.rowNote);
        TextView meta = v.findViewById(R.id.rowMeta);
        TextView amount = v.findViewById(R.id.rowAmount);

        String title = e.note.isEmpty() ? (e.isIncome() ? "Kamai" : "Kharcha") : e.note;
        note.setText(title);
        meta.setText(Dialogs.displayDay(e.day) + "  |  " + e.currency + "  |  "
                + (e.isIncome() ? "Kamai" : "Kharcha"));
        amount.setText((e.isIncome() ? "+" : "-") + Money.format(e.amount, e.currency));
        amount.setTextColor(Color.parseColor(e.isIncome() ? "#1B8A5A" : "#C0392B"));
        return v;
    }
}

class UdhaarAdapter extends BaseAdapter {
    private final Context ctx;
    private final List<Udhaar> data = new ArrayList<>();

    UdhaarAdapter(Context ctx) { this.ctx = ctx; }

    void setData(List<Udhaar> items) {
        data.clear();
        if (items != null) data.addAll(items);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return data.size(); }
    @Override public Udhaar getItem(int i) { return data.get(i); }
    @Override public long getItemId(int i) { return data.get(i).id; }

    @Override public View getView(int pos, View convert, ViewGroup parent) {
        View v = convert;
        if (v == null) v = LayoutInflater.from(ctx).inflate(R.layout.row_entry, parent, false);
        Udhaar u = data.get(pos);
        TextView note = v.findViewById(R.id.rowNote);
        TextView meta = v.findViewById(R.id.rowMeta);
        TextView amount = v.findViewById(R.id.rowAmount);

        note.setText(u.note.isEmpty() ? (u.gave() ? "Money given" : "Money taken") : u.note);
        meta.setText(Dialogs.displayDay(u.day) + "  |  " + u.currency + "  |  "
                + (u.gave() ? "Diya" : "Liya"));
        amount.setText((u.gave() ? "+" : "-") + Money.format(u.amount, u.currency));
        amount.setTextColor(Color.parseColor(u.gave() ? "#1B8A5A" : "#C0392B"));
        return v;
    }
}

class PersonsAdapter extends BaseAdapter {
    private final Context ctx;
    private final List<String> names = new ArrayList<>();
    private final List<Map<String, Long>> nets = new ArrayList<>();

    PersonsAdapter(Context ctx) { this.ctx = ctx; }

    void setData(Map<String, Map<String, Long>> data) {
        names.clear();
        nets.clear();
        for (Map.Entry<String, Map<String, Long>> e : data.entrySet()) {
            names.add(e.getKey());
            nets.add(e.getValue());
        }
        notifyDataSetChanged();
    }

    @Override public int getCount() { return names.size(); }
    @Override public String getItem(int i) { return names.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override public View getView(int pos, View convert, ViewGroup parent) {
        View v = convert;
        if (v == null) v = LayoutInflater.from(ctx).inflate(R.layout.row_person, parent, false);
        TextView name = v.findViewById(R.id.rowName);
        TextView net = v.findViewById(R.id.rowNet);
        name.setText(names.get(pos));
        net.setText(Ledger.netText(nets.get(pos)));
        return v;
    }
}
