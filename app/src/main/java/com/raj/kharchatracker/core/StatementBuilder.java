package com.raj.kharchatracker.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Builds the PDF statement as plain lines. No Android types here, so the exact
 * content (dates, notes, amounts, net totals) is covered by unit tests.
 */
public final class StatementBuilder {
    private StatementBuilder() {}

    public static final Comparator<Entry> BY_DAY = new Comparator<Entry>() {
        @Override public int compare(Entry a, Entry b) {
            int c = a.day.compareTo(b.day);
            if (c != 0) return c;
            return Long.compare(a.id, b.id);
        }
    };

    public static final Comparator<Udhaar> U_BY_DAY = new Comparator<Udhaar>() {
        @Override public int compare(Udhaar a, Udhaar b) {
            int c = a.day.compareTo(b.day);
            if (c != 0) return c;
            return Long.compare(a.id, b.id);
        }
    };

    /** yyyy-MM-dd -> dd-MM-yyyy (input is returned unchanged when it does not fit). */
    public static String displayDate(String isoDay) {
        if (isoDay == null) return "";
        String[] p = isoDay.split("-");
        if (p.length != 3) return isoDay;
        return p[2] + "-" + p[1] + "-" + p[0];
    }

    public static List<StatementLine> build(List<Entry> entries, List<Udhaar> udhaar, String generatedOn) {
        List<StatementLine> out = new ArrayList<>();
        out.add(new StatementLine("KharchaTracker Statement", "", StatementLine.TITLE));
        out.add(new StatementLine("Generated on " + generatedOn, "", StatementLine.NOTE));
        out.add(StatementLine.gap());

        // 1. Summary
        out.add(new StatementLine("1. Kharche and Kamai - summary by currency", "", StatementLine.SECTION));
        out.add(new StatementLine("Currency", "Income / Expense / Balance", StatementLine.COLHEAD));
        Map<String, Ledger.Totals> totals = Ledger.totalsByCurrency(entries);
        if (totals.isEmpty()) {
            out.add(new StatementLine("No entries yet", "", StatementLine.NOTE));
        } else {
            for (Map.Entry<String, Ledger.Totals> e : totals.entrySet()) {
                Ledger.Totals t = e.getValue();
                out.add(new StatementLine(e.getKey(),
                        Money.format(t.income, e.getKey()) + " / "
                                + Money.format(t.expense, e.getKey()) + " / "
                                + Money.format(t.balance(), e.getKey()), StatementLine.ROW));
            }
        }
        out.add(StatementLine.gap());

        // 2. Every entry on its own line
        out.add(new StatementLine("2. All entries (date, what it was for, amount)", "", StatementLine.SECTION));
        out.add(new StatementLine("Date   What it was for", "Amount", StatementLine.COLHEAD));
        List<Entry> sorted = new ArrayList<>(entries);
        java.util.Collections.sort(sorted, BY_DAY);
        if (sorted.isEmpty()) {
            out.add(new StatementLine("No entries yet", "", StatementLine.NOTE));
        } else {
            for (Entry en : sorted) {
                String what = displayDate(en.day) + "   " + (en.note.isEmpty() ? (en.isIncome() ? "Kamai" : "Kharcha") : en.note);
                String amount = en.currency + " " + (en.isIncome() ? "+" : "-") + Money.format(en.amount, en.currency);
                out.add(new StatementLine(what, amount, StatementLine.ROW));
            }
        }
        out.add(StatementLine.gap());

        // 3. Udhaar khata
        out.add(new StatementLine("3. Udhaar khata (who owes whom)", "", StatementLine.SECTION));
        if (udhaar.isEmpty()) {
            out.add(new StatementLine("No udhaar entries yet", "", StatementLine.NOTE));
        } else {
            Map<String, Map<String, Long>> nets = Ledger.personNets(udhaar);
            for (Map.Entry<String, Map<String, Long>> p : nets.entrySet()) {
                out.add(new StatementLine(p.getKey(), Ledger.netText(p.getValue()), StatementLine.COLHEAD));
                List<Udhaar> rows = new ArrayList<>();
                for (Udhaar u : udhaar) if (u.person.equalsIgnoreCase(p.getKey())) rows.add(u);
                java.util.Collections.sort(rows, U_BY_DAY);
                for (Udhaar u : rows) {
                    String what = displayDate(u.day) + "   " + (u.gave() ? "Diya" : "Liya")
                            + (u.note.isEmpty() ? "" : " - " + u.note);
                    String amount = u.currency + " " + (u.gave() ? "+" : "-") + Money.format(u.amount, u.currency);
                    out.add(new StatementLine(what, amount, StatementLine.ROW));
                }
                out.add(new StatementLine("Net for " + p.getKey(), Ledger.netText(p.getValue()), StatementLine.TOTAL));
                out.add(StatementLine.gap());
            }
        }

        // 4. Net total across all people
        Map<String, Long> netAll = Ledger.netAll(udhaar);
        if (!netAll.isEmpty()) {
            out.add(new StatementLine("4. Udhaar net total (all people)", "", StatementLine.SECTION));
            for (Map.Entry<String, Long> e : netAll.entrySet()) {
                long v = e.getValue();
                String text;
                if (v > 0) text = "People owe you " + Money.withCode(v, e.getKey());
                else if (v < 0) text = "You owe " + Money.withCode(-v, e.getKey());
                else text = "All settled";
                out.add(new StatementLine(e.getKey(), text, StatementLine.TOTAL));
            }
        }
        out.add(StatementLine.gap());
        out.add(new StatementLine("Made with KharchaTracker - data stays on this phone.", "", StatementLine.NOTE));
        return out;
    }
}
