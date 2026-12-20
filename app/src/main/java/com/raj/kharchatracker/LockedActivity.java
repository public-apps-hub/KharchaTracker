package com.raj.kharchatracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Base activity that puts the app behind the phone's own lock.
 * It asks again when the app comes back after a minute in the background.
 */
public abstract class LockedActivity extends Activity {
    private static final long RELOCK_AFTER_MS = 60_000L;
    private static long lastPauseAt = 0;

    private View lockView;
    private TextView errorText;
    private boolean unlocked = false;

    @Override protected void onResume() {
        super.onResume();
        boolean stale = lastPauseAt > 0 && System.currentTimeMillis() - lastPauseAt > RELOCK_AFTER_MS;
        if (!unlocked || stale) showLock();
    }

    @Override protected void onPause() {
        super.onPause();
        lastPauseAt = System.currentTimeMillis();
    }

    protected boolean isUnlocked() { return unlocked; }

    private void showLock() {
        unlocked = false;
        if (!LockHelper.deviceSecure(this)) {
            new AlertDialog.Builder(this, R.style.DialogTheme)
                    .setTitle("Phone lock not set")
                    .setMessage("KharchaTracker locks itself with your phone's own lock: fingerprint, face, PIN or pattern.\n\n"
                            + "This phone has no lock set, so the app cannot protect your entries. Set a phone lock, then open the app again.")
                    .setPositiveButton("Open security settings", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            try {
                                startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
                            } catch (Exception ignored) { }
                        }
                    })
                    .setNegativeButton("Continue without lock", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            unlocked = true;
                            hideLockView();
                        }
                    })
                    .setCancelable(false)
                    .show();
            return;
        }
        ViewGroup root = findViewById(android.R.id.content);
        if (lockView == null) lockView = buildLockView();
        if (lockView.getParent() == null) {
            root.addView(lockView, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        lockView.setVisibility(View.VISIBLE);
        askUnlock();
    }

    private void hideLockView() {
        if (lockView != null) lockView.setVisibility(View.GONE);
    }

    private void askUnlock() {
        if (errorText != null) errorText.setText("");
        LockHelper.requestUnlock(this, "Unlock KharchaTracker", "Use your phone lock", new LockHelper.Callback() {
            @Override public void onUnlocked() {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        unlocked = true;
                        hideLockView();
                    }
                });
            }
            @Override public void onFailed(final String reason) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (errorText != null) errorText.setText(reason);
                    }
                });
            }
        });
    }

    private View buildLockView() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#F4F6F8"));
        box.setPadding(Ui.dp(this, 32), Ui.dp(this, 32), Ui.dp(this, 32), Ui.dp(this, 32));

        TextView title = new TextView(this);
        title.setText("KharchaTracker is locked");
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#14212B"));
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 14);
        box.addView(title, tp);

        TextView sub = new TextView(this);
        sub.setText("Unlock with your phone lock - fingerprint, face, PIN or pattern.");
        sub.setTextSize(14);
        sub.setTextColor(Color.parseColor("#6B7A88"));
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(this, 8);
        box.addView(sub, sp);

        Button btn = new Button(this);
        btn.setText("Unlock");
        btn.setTextColor(Color.WHITE);
        btn.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1E6F5C"));
        bg.setCornerRadius(Ui.dp(this, 10));
        btn.setBackground(bg);
        btn.setPadding(Ui.dp(this, 28), Ui.dp(this, 10), Ui.dp(this, 28), Ui.dp(this, 10));
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { askUnlock(); }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = Ui.dp(this, 20);
        box.addView(btn, bp);

        errorText = new TextView(this);
        errorText.setTextSize(12);
        errorText.setTextColor(Color.parseColor("#B3261E"));
        errorText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ep.topMargin = Ui.dp(this, 12);
        box.addView(errorText, ep);
        return box;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == LockHelper.REQ_DEVICE_CREDENTIAL) {
            if (resultCode == RESULT_OK) {
                unlocked = true;
                hideLockView();
            } else if (errorText != null) {
                errorText.setText("Unlock cancelled");
            }
        }
    }
}
