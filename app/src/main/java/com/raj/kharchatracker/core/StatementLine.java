package com.raj.kharchatracker.core;

/** One drawable line of the PDF statement. Pure data so the content can be unit tested. */
public class StatementLine {
    public static final int TITLE = 0;
    public static final int SECTION = 1;
    public static final int COLHEAD = 2;
    public static final int ROW = 3;
    public static final int TOTAL = 4;
    public static final int NOTE = 5;
    public static final int GAP = 6;

    public final String left;
    public final String right;
    public final int style;

    public StatementLine(String left, String right, int style) {
        this.left = left == null ? "" : left;
        this.right = right == null ? "" : right;
        this.style = style;
    }

    public static StatementLine gap() { return new StatementLine("", "", GAP); }

    @Override public String toString() {
        if (right.isEmpty()) return left;
        return left + "  " + right;
    }
}
