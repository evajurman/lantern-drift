package io.github.evajurman.lanternhelper;

/**
 * Turns the raw snapshots Android gives us into something steady enough to look at.
 * Plain arithmetic with no Android classes, so it can be tested on any computer.
 */
final class Sound {
    static final int HEADER = 8;
    static final int NO_LEVEL = -9600; // what Android reports for silence, or when it can't measure

    /** Centered on 128, whatever the device sent. */
    byte[] wave = new byte[0];
    float roughness;      // about 1.3 for pure static, well under 1 for music
    float smoothRoughness; // the same after light smoothing
    boolean rough;
    boolean signed;
    boolean silent = true;
    boolean clipped; // overdriven: most samples pinned at the very top or bottom, as on the XREAL Aura
    float pinned;    // how much of this snapshot is pinned
    private float usuallyPinned;
    private int votes;
    private float steady;

    /** Reads one snapshot. Some devices center it on 0 instead of the documented 128. */
    void read(byte[] raw) {
        int n = raw.length;
        long documented = 0;
        long other = 0;
        int top = 0;
        int bottom = 0;
        for (byte v : raw) {
            documented += Math.abs((v & 0xff) - 128);
            other += Math.abs(v);
            if (v == -1) top++;
            if (v == 0) bottom++;
        }
        boolean flat = top == n || bottom == n || top == 0 && bottom == 0 && documented < 2L * n;
        pinned = flat ? 0 : (float) (top + bottom) / n;
        if (!flat) usuallyPinned += (pinned - usuallyPinned) * 0.1f;
        clipped = usuallyPinned > 0.12f;
        silent = documented < 2L * n || (signed && other < 2L * n);
        // Pinned samples (0 and 255) also look like a wave centered on 0, so they must not get a vote.
        if (clipped || pinned > 0.12f) {
            votes = 0;
            signed = false;
            silent = flat;
        } else if (!silent) votes = Math.max(0, Math.min(40, votes + (other * 10 < documented * 7 ? 1 : -1)));
        if (votes > 25) signed = true;
        if (votes < 15) signed = false;
        byte[] next = new byte[n];
        for (int i = 0; i < n; i++) next[i] = signed ? (byte) (raw[i] + 128) : raw[i];
        wave = next;
        if (silent) return;
        roughness = measure(next, 1);
        smoothRoughness = measure(next, 8);
        steady += (smoothRoughness - steady) * 0.03f;
        if (steady > 0.42f) rough = true;
        if (steady < 0.34f) rough = false;
    }

    /** How jagged the line is: average step between neighbors, compared with its average height. */
    private static float measure(byte[] w, int width) {
        float before = 0;
        float steps = 0;
        float height = 0;
        int sum = 0;
        for (int i = 0; i < w.length; i++) {
            sum += (w[i] & 0xff) - 128;
            if (i >= width) sum -= (w[i - width] & 0xff) - 128;
            if (i < width - 1) continue;
            float v = (float) sum / width;
            if (i >= width) steps += Math.abs(v - before);
            height += Math.abs(v);
            before = v;
        }
        return height < 1 ? 0 : steps / height;
    }

    /** What Lantern Drift receives: a short header with the true loudness, then the snapshot. */
    byte[] packet(int peakMb, int rmsMb, boolean asPlayed) {
        byte[] out = new byte[HEADER + wave.length];
        out[0] = 2;
        out[1] = (byte) ((asPlayed ? 1 : 0) | (peakMb > NO_LEVEL ? 2 : 0) | (rough ? 4 : 0) | (silent ? 8 : 0) | (clipped ? 16 : 0));
        out[2] = (byte) (peakMb >> 8);
        out[3] = (byte) peakMb;
        out[4] = (byte) (rmsMb >> 8);
        out[5] = (byte) rmsMb;
        System.arraycopy(wave, 0, out, HEADER, wave.length);
        return out;
    }
}
