package com.elpideus.gkcontrollerfix;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.zip.InflaterInputStream;

/** Applies Assembly-CSharp.gkw. Same format as apply() in ultrawide_fix.py. */
final class WidePatcher {
    final byte[] original, patched;
    private final byte[] patch;

    WidePatcher(byte[] patch) {
        this.patch = patch;
        original = Arrays.copyOfRange(patch, 4, 36);
        patched = Arrays.copyOfRange(patch, 36, 68);
    }

    static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1 << 16];
        for (int n; (n = in.read(buf)) >= 0; ) out.write(buf, 0, n);
        return out.toByteArray();
    }

    byte[] apply(byte[] old) throws IOException {
        int size = ByteBuffer.wrap(patch, 68, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        byte[] body = readAll(new InflaterInputStream(new java.io.ByteArrayInputStream(patch, 72, patch.length - 72)));
        ByteBuffer segments = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
        int count = segments.getInt();
        byte[] out = Arrays.copyOfRange(body, 4 + count * 8, body.length);
        if (out.length != size) throw new IOException("damaged patch file");
        int at = 0;
        for (int i = 0; i < count; i++) {
            int shift = segments.getInt(), length = segments.getInt();
            for (int t = Math.max(at, -shift); t < Math.min(at + length, old.length - shift); t++) out[t] += old[t + shift];
            at += length;
        }
        if (!Arrays.equals(sha256(out), patched)) throw new IOException("patching produced the wrong result");
        return out;
    }
}
