package com.raj.kharchatracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.raj.kharchatracker.core.Entry;
import com.raj.kharchatracker.core.Udhaar;

import java.util.ArrayList;
import java.util.List;

/** Local SQLite storage. Nothing leaves the phone. */
public class Db extends SQLiteOpenHelper {
    private static final String NAME = "kharchatracker.db";
    private static final int VERSION = 1;

    public Db(Context ctx) {
        super(ctx, NAME, null, VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE entries (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "kind TEXT NOT NULL," +
                "amount INTEGER NOT NULL," +
                "currency TEXT NOT NULL," +
                "note TEXT NOT NULL DEFAULT ''," +
                "day TEXT NOT NULL," +
                "created INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE udhaar (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "person TEXT NOT NULL," +
                "direction TEXT NOT NULL," +
                "amount INTEGER NOT NULL," +
                "currency TEXT NOT NULL," +
                "note TEXT NOT NULL DEFAULT ''," +
                "day TEXT NOT NULL," +
                "created INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 is the first release; nothing to migrate yet.
    }

    public long addEntry(Entry e) {
        ContentValues v = new ContentValues();
        v.put("kind", e.kind);
        v.put("amount", e.amount);
        v.put("currency", e.currency);
        v.put("note", e.note);
        v.put("day", e.day);
        v.put("created", e.created == 0 ? System.currentTimeMillis() : e.created);
        return getWritableDatabase().insert("entries", null, v);
    }

    public void deleteEntry(long id) {
        getWritableDatabase().delete("entries", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,kind,amount,currency,note,day,created FROM entries ORDER BY day DESC, id DESC", null);
        try {
            while (c.moveToNext()) {
                Entry e = new Entry();
                e.id = c.getLong(0);
                e.kind = c.getString(1);
                e.amount = c.getLong(2);
                e.currency = c.getString(3);
                e.note = c.getString(4);
                e.day = c.getString(5);
                e.created = c.getLong(6);
                out.add(e);
            }
        } finally { c.close(); }
        return out;
    }

    public long addUdhaar(Udhaar u) {
        ContentValues v = new ContentValues();
        v.put("person", u.person);
        v.put("direction", u.direction);
        v.put("amount", u.amount);
        v.put("currency", u.currency);
        v.put("note", u.note);
        v.put("day", u.day);
        v.put("created", u.created == 0 ? System.currentTimeMillis() : u.created);
        return getWritableDatabase().insert("udhaar", null, v);
    }

    public void deleteUdhaar(long id) {
        getWritableDatabase().delete("udhaar", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Udhaar> udhaar() {
        return udhaarQuery(null, null);
    }

    public List<Udhaar> udhaarFor(String person) {
        return udhaarQuery("person=?", new String[]{person});
    }

    private List<Udhaar> udhaarQuery(String where, String[] args) {
        List<Udhaar> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,person,direction,amount,currency,note,day,created FROM udhaar"
                        + (where == null ? "" : " WHERE " + where)
                        + " ORDER BY day DESC, id DESC", args);
        try {
            while (c.moveToNext()) {
                Udhaar u = new Udhaar();
                u.id = c.getLong(0);
                u.person = c.getString(1);
                u.direction = c.getString(2);
                u.amount = c.getLong(3);
                u.currency = c.getString(4);
                u.note = c.getString(5);
                u.day = c.getString(6);
                u.created = c.getLong(7);
                out.add(u);
            }
        } finally { c.close(); }
        return out;
    }
}
