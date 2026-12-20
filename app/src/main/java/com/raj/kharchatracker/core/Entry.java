package com.raj.kharchatracker.core;

/** One kharcha or kamai line. */
public class Entry {
    public static final String EXPENSE = "expense";
    public static final String INCOME = "income";

    public long id;
    public String kind = EXPENSE;   // expense | income
    public long amount;             // minor units, always positive
    public String currency = "INR";
    public String note = "";
    public String day = "";         // yyyy-MM-dd
    public long created;

    public boolean isIncome() { return INCOME.equals(kind); }

    /** +amount for income, -amount for expense. */
    public long signedAmount() { return isIncome() ? amount : -amount; }
}
