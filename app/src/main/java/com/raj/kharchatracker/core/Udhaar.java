package com.raj.kharchatracker.core;

/** One udhaar khata line: money given to a person, or taken from them. */
public class Udhaar {
    public static final String GAVE = "gave"; // I gave -> they owe me
    public static final String TOOK = "took"; // I took  -> I owe them

    public long id;
    public String person = "";
    public String direction = GAVE;
    public long amount;             // minor units, always positive
    public String currency = "INR";
    public String note = "";
    public String day = "";
    public long created;

    public boolean gave() { return GAVE.equals(direction); }

    /** Positive when the person owes me, negative when I owe them. */
    public long signedAmount() { return gave() ? amount : -amount; }
}
