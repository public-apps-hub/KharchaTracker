package com.raj.kharchatracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;

import com.raj.kharchatracker.core.Entry;
import com.raj.kharchatracker.core.Money;
import com.raj.kharchatracker.core.Udhaar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Add-entry dialogs for kharche/kamai and udhaar. */
public final class Dialogs {
    public static final String[] CURRENCIES = {
            "INR", "USD", "EUR", "GBP", "AED", "SAR", "AUD", "CAD", "SGD", "JPY", "CNY", "CHF"
    };
    private static final String OTHER = "Other currency...";

    private Dialogs() {}

    public interface OnSaved { void saved(); }

    interface DatePicked { void onPicked(String iso); }

    public static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String displayDay(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            SimpleDateFormat out = new SimpleDateFormat("dd MMM yyyy", Locale.US);
            String text = out.format(in.parse(iso));
            return iso.equals(todayIso()) ? "Today, " + text : text;
        } catch (Exception e) {
            return iso;
        }
    }

    static void pickDate(Context c, String iso, final DatePicked cb) {
        Calendar cal = Calendar.getInstance();
        try {
            String[] p = iso.split("-");
            cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        } catch (Exception ignored) { }
        new DatePickerDialog(c, new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(DatePicker view, int y, int m, int d) {
                cb.onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** Spinner with the common currencies plus a free-text "other" option. */
    static void setupCurrency(final Activity a, final Spinner spin, final String[] codeOut) {
        final List<String> items = new ArrayList<>();
        for (String c : CURRENCIES) items.add(c);
        items.add(OTHER);
        final ArrayAdapter<String> ad = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spin.setAdapter(ad);
        spin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private int previous = 0;
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                final String sel = items.get(pos);
                if (!OTHER.equals(sel)) { codeOut[0] = sel; previous = pos; return; }
                final EditText input = new EditText(a);
                input.setHint("3-letter code, e.g. NZD");
                input.setSingleLine(true);
                new AlertDialog.Builder(a, R.style.DialogTheme)
                        .setTitle("Other currency")
                        .setView(input)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                String code = input.getText().toString().trim().toUpperCase(Locale.US);
                                if (code.length() < 2 || code.length() > 4 || !code.matches("[A-Z]+")) {
                                    spin.setSelection(previous);
                                    return;
                                }
                                items.add(items.size() - 1, code);
                                ad.notifyDataSetChanged();
                                codeOut[0] = code;
                                spin.setSelection(items.indexOf(code));
                            }
                        })
                        .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { spin.setSelection(previous); }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override public void onCancel(DialogInterface d) { spin.setSelection(previous); }
                        })
                        .show();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    public static void entryDialog(final Activity a, final Db db, final OnSaved cb) {
        View v = LayoutInflater.from(a).inflate(R.layout.dialog_entry, null);
        final RadioGroup kind = v.findViewById(R.id.kindGroup);
        final EditText amount = v.findViewById(R.id.inputAmount);
        final EditText note = v.findViewById(R.id.inputNote);
        final Spinner spin = v.findViewById(R.id.spinCurrency);
        final Button btnDate = v.findViewById(R.id.btnDate);
        final String[] code = {"INR"};
        final String[] day = {todayIso()};

        setupCurrency(a, spin, code);
        btnDate.setText(displayDay(day[0]));
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                pickDate(a, day[0], new DatePicked() {
                    @Override public void onPicked(String iso) { day[0] = iso; btnDate.setText(displayDay(iso)); }
                });
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(a, R.style.DialogTheme)
                .setTitle("Add entry")
                .setView(v)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                long minor = Money.parse(amount.getText().toString(), code[0]);
                if (minor <= 0) {
                    amount.setError("Enter an amount bigger than 0");
                    amount.requestFocus();
                    return;
                }
                Entry e = new Entry();
                e.kind = kind.getCheckedRadioButtonId() == R.id.radioIncome ? Entry.INCOME : Entry.EXPENSE;
                e.amount = minor;
                e.currency = code[0];
                e.note = note.getText().toString().trim();
                e.day = day[0];
                e.created = System.currentTimeMillis();
                db.addEntry(e);
                dlg.dismiss();
                cb.saved();
            }
        });
    }

    public static void udhaarDialog(final Activity a, final Db db, final String presetPerson,
                                    final OnSaved cb) {
        View v = LayoutInflater.from(a).inflate(R.layout.dialog_udhaar, null);
        final AutoCompleteTextView person = v.findViewById(R.id.inputPerson);
        final RadioGroup dir = v.findViewById(R.id.dirGroup);
        final EditText amount = v.findViewById(R.id.inputAmount);
        final EditText note = v.findViewById(R.id.inputNote);
        final Spinner spin = v.findViewById(R.id.spinCurrency);
        final Button btnDate = v.findViewById(R.id.btnDate);
        final String[] code = {"INR"};
        final String[] day = {todayIso()};

        final List<String> names = com.raj.kharchatracker.core.Ledger.personNames(db.udhaar());
        ArrayAdapter<String> ad = new ArrayAdapter<>(a, android.R.layout.simple_dropdown_item_1line, names);
        person.setAdapter(ad);
        if (presetPerson != null) {
            person.setText(presetPerson);
            person.setEnabled(false);
        }

        setupCurrency(a, spin, code);
        btnDate.setText(displayDay(day[0]));
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                pickDate(a, day[0], new DatePicked() {
                    @Override public void onPicked(String iso) { day[0] = iso; btnDate.setText(displayDay(iso)); }
                });
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(a, R.style.DialogTheme)
                .setTitle("Add udhaar")
                .setView(v)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                String name = person.getText().toString().trim();
                if (name.isEmpty()) {
                    person.setError("Enter a name");
                    person.requestFocus();
                    return;
                }
                long minor = Money.parse(amount.getText().toString(), code[0]);
                if (minor <= 0) {
                    amount.setError("Enter an amount bigger than 0");
                    amount.requestFocus();
                    return;
                }
                Udhaar u = new Udhaar();
                u.person = name;
                u.direction = dir.getCheckedRadioButtonId() == R.id.radioTook ? Udhaar.TOOK : Udhaar.GAVE;
                u.amount = minor;
                u.currency = code[0];
                u.note = note.getText().toString().trim();
                u.day = day[0];
                u.created = System.currentTimeMillis();
                db.addUdhaar(u);
                dlg.dismiss();
                cb.saved();
            }
        });
    }
}
