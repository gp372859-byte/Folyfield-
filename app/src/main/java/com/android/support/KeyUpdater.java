package com.android.support;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

// Remote se key hashes + unki duration lata hai aur cache karta hai.
// Please don't replace listeners with lambda!
public class KeyUpdater {

    // keys.txt ki har line:  hash   ya   hash|3h   (m = minute, h = ghanta, d = din)
    // '#' se shuru line comment hai.
    // YOU/REPO apne GitHub username/repo se badlo.
    private static final String KEY_URL = "https://raw.githubusercontent.com/gp372859-byte/Key/main/keys.txt";
    private static final String PREF = "raj_keys";
    private static final long MIN_GAP_MS = 10 * 60 * 1000L; // 10 min se jaldi dobara fetch nahi

    // Net/cache na ho to yahi chalega. Format: hash|milliseconds (0 = unlimited)
    private static final String[] FALLBACK = {
            "12c49caa27693e48eeaf42912dc8db5372946cf68105d15a3229c2f0537831f4|0"
    };

    // -1 = key valid nahi, 0 = unlimited, >0 = duration (ms)
    public static long getDuration(Context c, String hash) {
        if (hash == null || hash.length() != 64) return -1;
        String saved = c.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("list", "");
        String[] lines = saved.length() > 0 ? saved.split("\n") : FALLBACK;
        for (String s : lines) {
            String[] p = s.split("\\|");
            if (p.length == 2 && p[0].equals(hash)) {
                try {
                    return Long.parseLong(p[1]);
                } catch (Exception e) {
                    return -1;
                }
            }
        }
        return -1;
    }

    // "3h" -> ms, "" -> 0 (unlimited), kharab format -> -1
    private static long parseDuration(String s) {
        s = s.trim();
        if (s.length() == 0) return 0;
        try {
            char u = s.charAt(s.length() - 1);
            long n = Long.parseLong(s.substring(0, s.length() - 1));
            if (n <= 0) return -1;
            if (u == 'm') return n * 60000L;
            if (u == 'h') return n * 3600000L;
            if (u == 'd') return n * 86400000L;
        } catch (Exception ignored) {
        }
        return -1;
    }

    public static void refresh(final Context c, final boolean force, final Runnable onDone) {
        final Context app = c.getApplicationContext();
        final SharedPreferences sp = app.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (!force && now - sp.getLong("t", 0) < MIN_GAP_MS) {
            if (onDone != null) onDone.run();
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection con = (HttpURLConnection) new URL(KEY_URL).openConnection();
                    con.setConnectTimeout(6000);
                    con.setReadTimeout(6000);
                    con.setRequestProperty("Cache-Control", "no-cache");
                    if (con.getResponseCode() == 200) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        int count = 0;
                        while ((line = br.readLine()) != null) {
                            line = line.trim().toLowerCase();
                            if (line.length() == 0 || line.startsWith("#")) continue;
                            String[] p = line.split("\\|");
                            String h = p[0].trim();
                            if (!h.matches("[0-9a-f]{64}")) continue;
                            long d = p.length > 1 ? parseDuration(p[1]) : 0;
                            if (d < 0) continue;
                            sb.append(h).append('|').append(d).append('\n');
                            count++;
                        }
                        br.close();
                        // khali/kharab response aaye to purani list mat mitao
                        if (count > 0) {
                            sp.edit().putString("list", sb.toString())
                                    .putLong("t", System.currentTimeMillis()).apply();
                        }
                    }
                    con.disconnect();
                } catch (Exception ignored) {
                }
                if (onDone != null) new Handler(Looper.getMainLooper()).post(onDone);
            }
        }).start();
    }
}
