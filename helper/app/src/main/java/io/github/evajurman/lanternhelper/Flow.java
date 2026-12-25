package io.github.evajurman.lanternhelper;

/**
 * Packs a continuous stream of sound for Lantern Drift, and keeps what the window shows.
 * Plain arithmetic with no Android classes, so it can be tested on any computer.
 */
final class Flow {
    static final int RATE = 48000;
    static final int FRAMES = 480; // a hundredth of a second
    static final int HEADER = 8;

    /** The latest thousandths of a second, centered on 128, for the window to draw. */
    final byte[] shape = new byte[1024];
    boolean silent = true; // exactly nothing, not just quiet
    float level;           // 0 to 1
    private int seq;

    Flow() {
        java.util.Arrays.fill(shape, (byte) 128);
    }

    /** Left and right take turns in the samples. Header: 3, flags (1: the app playing won't share its sound), counter, spare. */
    byte[] packet(short[] samples, int count, boolean blocked) {
        byte[] out = new byte[HEADER + count * 2];
        out[0] = 3;
        out[1] = (byte) (blocked ? 1 : 0);
        out[2] = (byte) (seq >> 8);
        out[3] = (byte) seq++;
        boolean nothing = true;
        double sum = 0;
        for (int i = 0; i < count; i++) {
            short v = samples[i];
            out[HEADER + i * 2] = (byte) v;
            out[HEADER + i * 2 + 1] = (byte) (v >> 8);
            nothing &= v == 0;
            sum += (double) v * v;
        }
        silent = nothing;
        level = (float) Math.min(1, Math.sqrt(sum / Math.max(1, count)) / 32768 * 3.5);
        int frames = Math.min(count / 2, shape.length);
        System.arraycopy(shape, frames, shape, 0, shape.length - frames);
        for (int i = 0; i < frames; i++) {
            int v = (samples[i * 2] + samples[i * 2 + 1]) / 256;
            shape[shape.length - frames + i] = (byte) (128 + Math.max(-127, Math.min(127, v)));
        }
        return out;
    }
}
