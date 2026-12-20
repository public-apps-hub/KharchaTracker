package com.raj.kharchatracker.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Totals and netting rules, kept free of Android so they can be unit tested. */
public final class Ledger {
    private Ledger() {}

    public static final class Totals {
        public long income;
        public long expense;
        public long balance() { return income - expense; }
        public void add(Entry e) {
            if (e.isIncome()) income += e.amount; else expense += e.amount;
        }
    }

    public static Map<String, Totals> totalsByCurrency(List<Entry> entries) {
        Map<String, Totals> out = new LinkedHashMap<>();
        for (Entry e : entries) {
            Totals t = out.get(e.currency);
            if (t == null) { t = new Totals(); out.put(e.currency, t); }
            t.add(e);
        }
        return out;
    }

    /** person -> currency -> signed net (positive = they owe me). */
    public static Map<String, Map<String, Long>> personNets(List<Udhaar> rows) {
        Map<String, Map<String, Long>> out = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Udhaar u : rows) {
            Map<String, Long> per = out.get(u.person);
            if (per == null) { per = new LinkedHashMap<>(); out.put(u.person, per); }
            Long cur = per.get(u.currency);
            per.put(u.currency, (cur == null ? 0L : cur) + u.signedAmount());
        }
        return out;
    }

    /** currency -> signed net across every person (positive = people owe me). */
    public static Map<String, Long> netAll(List<Udhaar> rows) {
        Map<String, Long> out = new LinkedHashMap<>();
        for (Udhaar u : rows) {
            Long cur = out.get(u.currency);
            out.put(u.currency, (cur == null ? 0L : cur) + u.signedAmount());
        }
        return out;
    }

    public static List<String> personNames(List<Udhaar> rows) {
        Map<String, Boolean> seen = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Udhaar u : rows) seen.put(u.person, Boolean.TRUE);
        return new ArrayList<>(seen.keySet());
    }

    /** "They owe you INR 500.00" style summary for one person. */
    public static String netText(Map<String, Long> perCurrency) {
        if (perCurrency == null || perCurrency.isEmpty()) return "No entries yet";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> e : perCurrency.entrySet()) {
            if (sb.length() > 0) sb.append("  |  ");
            long v = e.getValue();
            if (v > 0) sb.append("owes you ").append(Money.withCode(v, e.getKey()));
            else if (v < 0) sb.append("you owe ").append(Money.withCode(-v, e.getKey()));
            else sb.append("settled ").append(e.getKey());
        }
        return sb.toString();
    }

    /** Newest first, then by id. */
    public static <T> void sortNewestFirst(List<T> list, java.util.Comparator<T> cmp) {
        Collections.sort(list, cmp);
    }
}
