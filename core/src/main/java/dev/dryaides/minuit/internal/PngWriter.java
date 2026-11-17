package dev.dryaides.minuit.internal;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** ARGB pixels to the bytes of an RGBA PNG, for files the game reads back as textures. Not API. */
public final class PngWriter {

    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private PngWriter() {
    }

    public static byte[] encode(int w, int h, int[] argb) {
        byte[] raw = new byte[h * (1 + w * 4)];
        int at = 0;
        for (int y = 0; y < h; y++) {
            raw[at++] = 0;
            for (int x = 0; x < w; x++) {
                int c = argb[y * w + x];
                raw[at++] = (byte) (c >> 16);
                raw[at++] = (byte) (c >> 8);
                raw[at++] = (byte) c;
                raw[at++] = (byte) (c >>> 24);
            }
        }
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream packed = new ByteArrayOutputStream(raw.length / 4 + 64);
        byte[] buf = new byte[8192];
        while (!deflater.finished()) {
            packed.write(buf, 0, deflater.deflate(buf));
        }
        deflater.end();

        ByteArrayOutputStream out = new ByteArrayOutputStream(packed.size() + 64);
        out.write(SIGNATURE, 0, SIGNATURE.length);
        byte[] header = new byte[13];
        put(header, 0, w);
        put(header, 4, h);
        header[8] = 8;
        header[9] = 6;
        chunk(out, "IHDR", header);
        chunk(out, "IDAT", packed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data) {
        byte[] len = new byte[4];
        put(len, 0, data.length);
        out.write(len, 0, len.length);
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        out.write(name, 0, name.length);
        out.write(data, 0, data.length);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        byte[] sum = new byte[4];
        put(sum, 0, (int) crc.getValue());
        out.write(sum, 0, sum.length);
    }

    private static void put(byte[] to, int at, int v) {
        to[at] = (byte) (v >>> 24);
        to[at + 1] = (byte) (v >>> 16);
        to[at + 2] = (byte) (v >>> 8);
        to[at + 3] = (byte) v;
    }
}
