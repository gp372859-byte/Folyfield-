package com.android.support;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

// Key login panel (alag file). Menu.java sirf Login.createPanel() / Login.isLoggedIn() bulata hai.
// Valid keys + duration KeyUpdater se aate hain (online keys.txt).
// Please don't replace listeners with lambda!
public class Login {

    private static final String PREF = "raj_login";

    private static final int ACCENT = Color.parseColor("#E53935");
    private static final int ACCENT_DARK = Color.parseColor("#8E1B1B");
    private static final int GOOD = Color.parseColor("#43D17A");

    // ---------------------------------------------------------------- logic
    private static String sha256(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.trim().getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // Clock peeche karke time badhane se bachne ke liye: aakhri dekha hua time yaad rakhte hain
    private static long now(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long n = System.currentTimeMillis();
        long last = sp.getLong("last", 0);
        if (n < last) return last;
        sp.edit().putLong("last", n).apply();
        return n;
    }

    // -1 = login nahi/expired, 0 = unlimited, >0 = kitne ms bache
    public static long timeLeft(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String k = sp.getString("k", "");
        long dur = KeyUpdater.getDuration(c, k);
        if (dur < 0) return -1;
        if (dur == 0) return 0;
        long first = sp.getLong("u_" + k, 0);
        if (first == 0) return -1;
        long left = dur - (now(c) - first);
        return left > 0 ? left : -1;
    }

    public static boolean isLoggedIn(Context c) {
        KeyUpdater.refresh(c, false, null); // background update, revoke agle check pe lag jayega
        return timeLeft(c) != -1;
    }

    // Logout sirf "k" hatata hai, "u_..." (pehli login ka time) nahi,
    // isliye expired key logout karke dobara nahi chalti.
    public static void logout(Context c) {
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("k").apply();
    }

    public static String fmtLeft(long ms) {
        long s = ms / 1000;
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    // ---------------------------------------------------------------- ui
    private static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static GradientDrawable box(Context c, int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    public static LinearLayout createPanel(final Context ctx, final boolean overlayRequired, final Runnable onSuccess) {
        KeyUpdater.refresh(ctx, false, null);

        final LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(ctx, 16), dp(ctx, 18), dp(ctx, 16), dp(ctx, 18));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#1B1B2B"), Color.parseColor("#0C0C14")});
        bg.setCornerRadius(dp(ctx, 16));
        bg.setStroke(dp(ctx, 1), ACCENT_DARK);
        root.setBackground(bg);
        LinearLayout.LayoutParams rootLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rootLp.setMargins(dp(ctx, 8), dp(ctx, 10), dp(ctx, 8), dp(ctx, 10));
        root.setLayoutParams(rootLp);

        // lock icon (dheere dheere dhadakta hai)
        final TextView lock = new TextView(ctx);
        lock.setText("\uD83D\uDD12");
        lock.setTextSize(34f);
        lock.setGravity(Gravity.CENTER);
        root.addView(lock);

        AnimatorSet pulse = new AnimatorSet();
        ObjectAnimator sx = ObjectAnimator.ofFloat(lock, "scaleX", 1f, 1.14f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(lock, "scaleY", 1f, 1.14f);
        sx.setRepeatCount(ValueAnimator.INFINITE);
        sx.setRepeatMode(ValueAnimator.REVERSE);
        sy.setRepeatCount(ValueAnimator.INFINITE);
        sy.setRepeatMode(ValueAnimator.REVERSE);
        pulse.playTogether(sx, sy);
        pulse.setDuration(900);
        pulse.start();

        TextView title = new TextView(ctx);
        title.setText("LOGIN");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        if (Build.VERSION.SDK_INT >= 21) title.setLetterSpacing(0.25f);
        title.setPadding(0, dp(ctx, 4), 0, 0);
        root.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText("Enter your key to unlock all features");
        sub.setTextColor(Color.parseColor("#9AA0B4"));
        sub.setTextSize(12f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(ctx, 2), 0, dp(ctx, 14));
        root.addView(sub);

        // key box (touch par keyboard wala dialog khulta hai: floating window mein seedha EditText type nahi hota)
        final String[] keyHolder = {""};
        final TextView field = new TextView(ctx);
        field.setText("Enter your key");
        field.setTextColor(Color.parseColor("#6B7088"));
        field.setTextSize(14f);
        field.setGravity(Gravity.CENTER);
        field.setSingleLine(true);
        field.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12));
        field.setBackground(box(ctx, Color.parseColor("#0E0E16"), Color.parseColor("#34344A"), 10));
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        field.setLayoutParams(fLp);
        root.addView(field);

        final TextView status = new TextView(ctx);
        status.setTextSize(12f);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(ctx, 8), 0, dp(ctx, 4));
        status.setText(" ");
        root.addView(status);

        final Button btn = new Button(ctx);
        btn.setText("LOGIN");
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable btnBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{ACCENT, ACCENT_DARK});
        btnBg.setCornerRadius(dp(ctx, 10));
        btn.setBackground(btnBg);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 44));
        bLp.setMargins(0, dp(ctx, 4), 0, 0);
        btn.setLayoutParams(bLp);
        root.addView(btn);

        // ---- key daalne ka dialog
        field.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder b = new AlertDialog.Builder(ctx);
                final EditText et = new EditText(ctx);
                et.setHint("Enter your key");
                et.setSingleLine(true);
                et.setInputType(InputType.TYPE_CLASS_TEXT);
                et.setText(keyHolder[0]);
                et.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                    @Override
                    public void onFocusChange(View v, boolean hasFocus) {
                        InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (hasFocus) {
                            imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
                        } else {
                            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                        }
                    }
                });
                et.requestFocus();

                LinearLayout wrap = new LinearLayout(ctx);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.setPadding(dp(ctx, 16), dp(ctx, 8), dp(ctx, 16), 0);
                wrap.addView(et);
                b.setTitle("Enter your key");
                b.setView(wrap);
                b.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        keyHolder[0] = et.getText().toString().trim();
                        if (keyHolder[0].length() == 0) {
                            field.setText("Enter your key");
                            field.setTextColor(Color.parseColor("#6B7088"));
                        } else {
                            StringBuilder dots = new StringBuilder();
                            for (int i = 0; i < keyHolder[0].length() && i < 24; i++) dots.append('\u2022');
                            field.setText(dots.toString());
                            field.setTextColor(Color.WHITE);
                        }
                        status.setText(" ");
                    }
                });
                b.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                        imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                });
                if (overlayRequired) {
                    AlertDialog dlg = b.create();
                    dlg.getWindow().setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
                    dlg.show();
                } else {
                    b.show();
                }
            }
        });

        // ---- login button
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (keyHolder[0].length() == 0) {
                    status.setTextColor(ACCENT);
                    status.setText("Enter your key first");
                    shake(ctx, field);
                    return;
                }
                doLogin(ctx, root, status, keyHolder[0], true, onSuccess);
            }
        });

        // ---- aate waqt slide-up + fade-in
        root.setAlpha(0f);
        root.setTranslationY(dp(ctx, 24));
        root.post(new Runnable() {
            @Override
            public void run() {
                root.animate().alpha(1f).translationY(0f).setDuration(450)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
        });

        return root;
    }

    // Key check. Agar key list mein nahi mili aur canRetry true hai, to ek baar
    // latest list online se mangwa kar dobara check karta hai (nayi key turant chale).
    private static void doLogin(final Context ctx, final LinearLayout root, final TextView status,
                                final String key, final boolean canRetry, final Runnable onSuccess) {
        String h = sha256(key);
        long dur = KeyUpdater.getDuration(ctx, h);

        if (dur < 0) {
            if (canRetry) {
                status.setTextColor(Color.parseColor("#9AA0B4"));
                status.setText("Checking...");
                KeyUpdater.refresh(ctx, true, new Runnable() {
                    @Override
                    public void run() {
                        doLogin(ctx, root, status, key, false, onSuccess);
                    }
                });
                return;
            }
            status.setTextColor(ACCENT);
            status.setText("Invalid key");
            shake(ctx, root);
            return;
        }

        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long n = now(ctx);
        long first = sp.getLong("u_" + h, 0);
        if (dur > 0) {
            if (first == 0) {
                first = n; // pehli baar: timer abhi se shuru
                sp.edit().putLong("u_" + h, first).apply();
            }
            if (n - first >= dur) {
                status.setTextColor(ACCENT);
                status.setText("Key expired");
                shake(ctx, root);
                return;
            }
        }

        sp.edit().putString("k", h).apply();
        status.setTextColor(GOOD);
        status.setText(dur > 0
                ? "Login successful \u2713  (" + fmtLeft(dur - (n - first)) + " left)"
                : "Login successful \u2713");
        // fade + chhota hokar gayab, phir features
        root.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(320)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (onSuccess != null) onSuccess.run();
                    }
                }).start();
    }

    private static void shake(Context c, View v) {
        int d = dp(c, 10);
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationX", 0, -d, d, -d * 0.8f, d * 0.8f, -d * 0.4f, d * 0.4f, 0);
        a.setDuration(420);
        a.start();
    }
}
