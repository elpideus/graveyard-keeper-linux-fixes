package com.elpideus.gkcontrollerfix;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** Finds Rewired's "Always use Unity input" flag in a Unity data file. Same rule as controller_fix.py. */
final class Patcher {
    static final class Hit {
        final long offset;
        final int value;
        Hit(long offset, int value) { this.offset = offset; this.value = value; }
    }

    private static final int[] BEFORE = {0, 1, 1};
    private static final int[] AFTER = {0, 0, 0, 0, 0, 0, 0, 1, 1, 1};

    private static byte[] pattern(int flag) {
        ByteBuffer b = ByteBuffer.allocate((BEFORE.length + 1 + AFTER.length) * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int v : BEFORE) b.putInt(v);
        b.putInt(flag);
        for (int v : AFTER) b.putInt(v);
        return b.array();
    }

    static boolean isDataFile(String name) {
        return name.startsWith("level") && !name.contains(".") || name.endsWith(".assets");
    }

    static List<Hit> find(InputStream in) throws IOException {
        byte[][] patterns = {pattern(0), pattern(1)};
        int length = patterns[0].length;
        byte[] buf = new byte[1 << 20];
        List<Hit> hits = new ArrayList<>();
        long base = 0;
        int kept = 0;
        int read;
        while ((read = in.read(buf, kept, buf.length - kept)) >= 0) {
            int size = kept + read;
            int last = size - length;
            for (int i = 0; i <= last; i++) {
                for (int flag = 0; flag < 2; flag++) {
                    byte[] p = patterns[flag];
                    int j = 0;
                    while (j < length && buf[i + j] == p[j]) j++;
                    if (j == length) hits.add(new Hit(base + i + BEFORE.length * 4, flag));
                }
            }
            int done = Math.max(last + 1, 0);
            kept = size - done;
            System.arraycopy(buf, done, buf, 0, kept);
            base += done;
        }
        return hits;
    }
}
