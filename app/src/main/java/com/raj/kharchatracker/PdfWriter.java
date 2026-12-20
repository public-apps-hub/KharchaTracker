package com.raj.kharchatracker;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.raj.kharchatracker.core.StatementLine;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Draws the statement lines onto A4 pages. */
public final class PdfWriter {
    private static final int PAGE_W = 595;
    private static final int PAGE_H = 842;
    private static final int MARGIN = 40;

    private PdfWriter() {}

    public static void write(List<StatementLine> lines, OutputStream out) throws IOException {
        PdfDocument doc = new PdfDocument();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
        Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
        float contentW = PAGE_W - MARGIN * 2f;

        int pageNo = 0;
        PdfDocument.Page page = null;
        Canvas canvas = null;
        float y = 0;

        for (StatementLine line : lines) {
            int style = line.style;
            if (style == StatementLine.GAP) { y += 10; continue; }

            paint.setTypeface(style == StatementLine.TITLE || style == StatementLine.SECTION
                    || style == StatementLine.TOTAL || style == StatementLine.COLHEAD ? bold : regular);
            paint.setTextSize(sizeFor(style));
            paint.setColor(colorFor(style));

            float rightW = 0;
            if (!line.right.isEmpty()) {
                float rw = paint.measureText(line.right);
                rightW = Math.min(rw + 14, contentW * 0.55f);
            }
            List<String> wrapped = wrap(line.left, paint, contentW - rightW);
            if (wrapped.isEmpty()) wrapped.add("");
            float lineH = paint.getTextSize() * 1.45f;

            if (page == null || y + lineH * wrapped.size() > PAGE_H - MARGIN - 26) {
                if (page != null) finishPage(doc, page, paint, regular, pageNo);
                pageNo++;
                page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create());
                canvas = page.getCanvas();
                canvas.drawColor(Color.WHITE);
                y = MARGIN;
                paint.setTextSize(sizeFor(style));
            }

            float firstBaseline = y + paint.getTextSize();
            for (int i = 0; i < wrapped.size(); i++) {
                canvas.drawText(wrapped.get(i), MARGIN, firstBaseline + i * lineH, paint);
            }
            if (!line.right.isEmpty()) {
                canvas.drawText(line.right, PAGE_W - MARGIN - paint.measureText(line.right), firstBaseline, paint);
            }
            if (style == StatementLine.SECTION) {
                paint.setColor(Color.parseColor("#C9D6CF"));
                canvas.drawRect(MARGIN, firstBaseline + 6, PAGE_W - MARGIN, firstBaseline + 7, paint);
                y += 6;
            }
            y += lineH * wrapped.size();
        }
        if (page != null) finishPage(doc, page, paint, regular, pageNo);
        doc.writeTo(out);
        doc.close();
    }

    private static void finishPage(PdfDocument doc, PdfDocument.Page page, Paint paint,
                                   Typeface regular, int pageNo) {
        Canvas c = page.getCanvas();
        paint.setTypeface(regular);
        paint.setTextSize(8f);
        paint.setColor(Color.parseColor("#8A9AA6"));
        String left = "KharchaTracker";
        c.drawText(left, MARGIN, PAGE_H - 24, paint);
        String right = "Page " + pageNo;
        c.drawText(right, PAGE_W - MARGIN - paint.measureText(right), PAGE_H - 24, paint);
        doc.finishPage(page);
    }

    private static float sizeFor(int style) {
        switch (style) {
            case StatementLine.TITLE: return 19f;
            case StatementLine.SECTION: return 12f;
            case StatementLine.COLHEAD: return 9.5f;
            case StatementLine.TOTAL: return 10.5f;
            case StatementLine.NOTE: return 8.5f;
            default: return 10f;
        }
    }

    private static int colorFor(int style) {
        switch (style) {
            case StatementLine.TITLE: return Color.parseColor("#14212B");
            case StatementLine.SECTION: return Color.parseColor("#1E6F5C");
            case StatementLine.COLHEAD: return Color.parseColor("#4A5A68");
            case StatementLine.TOTAL: return Color.parseColor("#14212B");
            case StatementLine.NOTE: return Color.parseColor("#6B7A88");
            default: return Color.parseColor("#1F2D38");
        }
    }

    static List<String> wrap(String text, Paint paint, float maxWidth) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        if (maxWidth < 40) maxWidth = 40;
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            String candidate = cur.length() == 0 ? w : cur + " " + w;
            if (paint.measureText(candidate) <= maxWidth) {
                cur.setLength(0);
                cur.append(candidate);
            } else {
                if (cur.length() > 0) { out.add(cur.toString()); cur.setLength(0); }
                // very long single word: hard break
                while (paint.measureText(w) > maxWidth && w.length() > 1) {
                    int cut = w.length() - 1;
                    while (cut > 1 && paint.measureText(w.substring(0, cut)) > maxWidth) cut--;
                    out.add(w.substring(0, cut));
                    w = w.substring(cut);
                }
                cur.append(w);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }
}
