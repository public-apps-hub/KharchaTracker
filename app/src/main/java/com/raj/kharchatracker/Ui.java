package com.raj.kharchatracker;

import android.content.Context;
import android.util.TypedValue;

public final class Ui {
    private Ui() {}

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }
}
