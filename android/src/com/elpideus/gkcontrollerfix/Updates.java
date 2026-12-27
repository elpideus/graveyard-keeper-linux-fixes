package com.elpideus.gkcontrollerfix;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Asks GitHub for the newest release. Sends nothing about the user or the game. */
final class Updates {
    private static final String REPO = "elpideus/graveyard-keeper-controller-fix";
    static final String PAGE = "https://github.com/" + REPO + "/releases/latest";

    static String latest() throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + REPO + "/releases/latest").openConnection();
        c.setConnectTimeout(10_000);
        c.setReadTimeout(10_000);
        c.setRequestProperty("User-Agent", "GKControllerFix");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) >= 0; ) out.write(buf, 0, n);
            Matcher m = Pattern.compile("\"tag_name\"\\s*:\\s*\"v?([0-9.]+)\"").matcher(out.toString("UTF-8"));
            if (!m.find()) throw new IOException("no release tag");
            return m.group(1);
        } finally {
            c.disconnect();
        }
    }

    static boolean isNewer(String latest, String installed) {
        String[] a = latest.split("\\."), b = installed.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? Integer.parseInt(a[i]) : 0;
            int y = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (x != y) return x > y;
        }
        return false;
    }
}
