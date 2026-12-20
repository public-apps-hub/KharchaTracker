package com.raj.kharchatracker.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Currency parsing and formatting. Amounts are stored as minor units (paise/cents). */
public final class Money {
    private Money() {}

    public static int decimals(String code) {
        if (code == null) return 2;
        switch (code.toUpperCase(Locale.US)) {
            case "JPY": case "KRW": case "VND": case "CLP": case "ISK": case "HUF": return 0;
            case "KWD": case "BHD": case "OMR": case "TND": case "JOD": case "IQD": return 3;
            default: return 2;
        }
    }

    /** Parses "1,234.50", "500", "-20" into minor units. Returns -1 when the text is not a number. */
    public static long parse(String input, String code) {
        if (input == null) return -1;
        String s = input.trim();
        StringBuilder sb = new StringBuilder();
        boolean neg = false;
        int dots = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
            else if (c == '.' || c == ',') {
                if (c == '.') { dots++; sb.append('.'); }
            } else if (c == '-') neg = true;
        }
        String cleaned = sb.toString();
        if (cleaned.isEmpty() || cleaned.equals(".") || dots > 1) return -1;
        try {
            int d = decimals(code);
            BigDecimal bd = new BigDecimal(cleaned).setScale(d, RoundingMode.HALF_UP);
            long v = bd.movePointRight(d).longValueExact();
            return neg ? -v : v;
        } catch (Exception e) {
            return -1;
        }
    }

    /** 123456 -> "1,234.56" */
    public static String format(long minor, String code) {
        int d = decimals(code);
        BigDecimal bd = BigDecimal.valueOf(minor, d);
        boolean neg = bd.signum() < 0;
        String plain = bd.abs().toPlainString();
        int dot = plain.indexOf('.');
        String intPart = dot < 0 ? plain : plain.substring(0, dot);
        String frac = dot < 0 ? "" : plain.substring(dot);
        return (neg ? "-" : "") + group(intPart) + frac;
    }

    public static String withCode(long minor, String code) {
        return code + " " + format(minor, code);
    }

    static String group(String digits) {
        StringBuilder out = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            out.append(digits.charAt(i));
            int remaining = n - 1 - i;
            if (remaining > 0 && remaining % 3 == 0) out.append(',');
        }
        return out.toString();
    }
}
