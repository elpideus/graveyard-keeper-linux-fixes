package com.elpideus.gkcontrollerfix;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** Finds Rewired's input source settings in a Unity data file. Same rule as controller_fix.py. */
final class PadPatcher {
    /** {always use Unity input, Windows source, macOS source, Linux source} */
    static final int[][] STATES = {
            {0, 0, 0, 0},   // the game as shipped: Linux source "Native"
            {1, 0, 0, 0},   // the 1.0.0 fix: Unity input
            {0, 0, 0, 10},  // the fix: Linux source "SDL2"
    };
    static final int ORIGINAL = 0;
    static final int FIXED = 2;

    static final class Hit {
        final long offset;
        final int state;
        Hit(long offset, int state) { this.offset = offset; this.state = state; }
    }

    private static final int[] BEFORE = {0, 1, 1};
    private static final int[] AFTER = {0, 0, 0, 0, 1, 1, 1};

    static byte[] bytes(int[]... groups) {
        int count = 0;
        for (int[] g : groups) count += g.length;
        ByteBuffer b = ByteBuffer.allocate(count * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int[] g : groups) for (int v : g) b.putInt(v);
        return b.array();
    }

    static boolean isDataFile(String name) {
        return name.startsWith("level") && !name.contains(".") || name.endsWith(".assets");
    }

    static List<Hit> find(InputStream in) throws IOException {
        byte[][] patterns = new byte[STATES.length][];
        for (int s = 0; s < STATES.length; s++) patterns[s] = bytes(BEFORE, STATES[s], AFTER);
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
                for (int state = 0; state < STATES.length; state++) {
                    byte[] p = patterns[state];
                    int j = 0;
                    while (j < length && buf[i + j] == p[j]) j++;
                    if (j == length) hits.add(new Hit(base + i + BEFORE.length * 4, state));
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
