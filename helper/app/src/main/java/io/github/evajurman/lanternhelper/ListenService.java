package io.github.evajurman.lanternhelper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.audiofx.Visualizer;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;

import java.io.IOException;

/**
 * Follows whatever sound the device is playing, as a continuous stream, or in the older way as separate snapshots.
 * Nothing is recorded or saved, and nothing leaves the device: only the newest moment is kept, in memory,
 * and {@link Link} hands it to Lantern Drift when that page is open here.
 */
public class ListenService extends Service {
    static final String STOP = "stop";
    static final String CODE = "code"; // the answer to Android's sharing question, when streaming
    static final String DATA = "data";
    private static final String CHANNEL = "listening";

    // Read by the window. Written only by this service.
    static volatile boolean running;
    static volatile String error;
    static volatile byte[] wave;
    static volatile boolean rough;
    static volatile boolean clipped;
    static volatile float loudness; // 0 to 1, for the meter
    static volatile String report = "";
    static volatile boolean hearing;
    static volatile boolean streaming;
    static volatile boolean blocked; // music is playing, but its app won't share the sound
    static volatile int pages;
    static volatile String linkError;

    // How it went while the window was hidden, which is what XR does to it.
    static volatile boolean windowHidden;
    static volatile long hiddenMs;
    static volatile long hiddenHeardMs;

    private HandlerThread thread;
    private Handler handler;
    private Visualizer visualizer;
    private MediaProjection projection;
    private AudioRecord record;
    private AudioManager audio;
    private final Flow flow = new Flow();
    private final short[] piece = new short[Flow.FRAMES * 2];
    private long lastSound;
    private Link link;
    private Sound sound;
    private boolean asPlayed;
    private boolean measuring;
    private long lastReport;
    private int quietest;
    private final float[] pinnedIn = {-1, -1}; // average for normalized, as played
    private final byte[][] lastIn = new byte[2][];
    private int settled;
    private int loudest;
    private long lastTick;
    private long lastHeard;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (thread != null) return START_NOT_STICKY;
        error = null;
        Intent consent = intent == null ? null : sharingAnswer(intent);
        int code = intent == null ? 0 : intent.getIntExtra(CODE, 0);
        streaming = consent != null;
        blocked = false;
        try {
            startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    | (streaming ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION : 0));
        } catch (RuntimeException e) {
            error = "Android refused to let it run in the background: " + e.getMessage();
            stopSelf();
            return START_NOT_STICKY;
        }
        thread = new HandlerThread("listen");
        thread.start();
        handler = new Handler(thread.getLooper());
        audio = getSystemService(AudioManager.class);
        if (streaming) handler.post(() -> openStream(code, consent));
        else handler.post(this::open);
        return START_NOT_STICKY;
    }

    @SuppressWarnings("deprecation") // the newer call only exists from Android 13
    private static Intent sharingAnswer(Intent intent) {
        return intent.getParcelableExtra(DATA);
    }

    private void openStream(int code, Intent consent) {
        try {
            projection = getSystemService(MediaProjectionManager.class).getMediaProjection(code, consent);
            projection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    if (!running) return; // we ended it ourselves
                    error = "Android stopped sharing the sound. Press Start listening to go on.";
                    stopSelf();
                }
            }, handler);
            AudioFormat format = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(Flow.RATE).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build();
            int room = AudioRecord.getMinBufferSize(Flow.RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            record = new AudioRecord.Builder().setAudioFormat(format)
                    .setBufferSizeInBytes(Math.max(room, Flow.FRAMES * 4 * 6))
                    .setAudioPlaybackCaptureConfig(new AudioPlaybackCaptureConfiguration.Builder(projection)
                            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                            .addMatchingUsage(AudioAttributes.USAGE_GAME)
                            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build())
                    .build();
            record.startRecording();
            if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException("it never started");
            lastTick = lastSound = SystemClock.elapsedRealtime();
            lastHeard = 0;
            loudest = 0;
            linkError = null;
            try {
                link = new Link();
            } catch (IOException e) {
                linkError = "It can hear the music, but can't talk to Lantern Drift: " + e.getMessage();
            }
            running = true;
            handler.post(this::pump);
        } catch (RuntimeException e) {
            error = "This device won't share its sound: " + e.getMessage();
            stopSelf();
        }
    }

    /** Passes on one hundredth of a second, then queues itself again. Reading waits until that much has played. */
    private void pump() {
        if (record == null) return;
        int got = record.read(piece, 0, piece.length);
        if (got < 0) {
            error = "Lost the sound (code " + got + ").";
            stopSelf();
            return;
        }
        long now = SystemClock.elapsedRealtime();
        byte[] packet = flow.packet(piece, got, blocked);
        boolean playing = audio.isMusicActive();
        if (!flow.silent) lastHeard = lastSound = now;
        else if (!playing) lastSound = now;
        blocked = now - lastSound > 2500; // something has been playing, yet every sample is exactly zero
        hearing = lastHeard > 0 && now - lastHeard < 600;
        rough = clipped = false;
        loudness = flow.level;
        wave = flow.shape.clone();
        if (link != null) {
            link.send(packet, 25);
            pages = link.count();
        }
        if (now - lastReport > 500) {
            lastReport = now;
            report = "Lantern Helper report\n" + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                    + ", Android " + android.os.Build.VERSION.RELEASE + " (" + android.os.Build.VERSION.SDK_INT + ")"
                    + "\ncontinuous stream, " + record.getSampleRate() + " Hz, " + record.getChannelCount() + " channels"
                    + "\nmusic playing: " + playing + ", heard: " + hearing + ", blocked: " + blocked
                    + "\nlevel now " + Math.round(flow.level * 100) + "%, pages connected " + pages;
        }
        if (windowHidden) {
            hiddenMs += now - lastTick;
            if (hearing) hiddenHeardMs += now - lastTick;
        }
        lastTick = now;
        handler.post(this::pump);
    }

    private void open() {
        try {
            visualizer = new Visualizer(0); // 0 means everything the device is playing
            visualizer.setEnabled(false);
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            // As played keeps soft music soft. Very quiet sound switches to normalized, where 8 bits still
            // hold a clean shape, and the measured level puts the true loudness back.
            asPlayed = visualizer.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED) == Visualizer.SUCCESS;
            measuring = visualizer.setMeasurementMode(Visualizer.MEASUREMENT_MODE_PEAK_RMS) == Visualizer.SUCCESS;
            sound = new Sound();
            quietest = Integer.MAX_VALUE;
            pinnedIn[0] = pinnedIn[1] = -1;
            settled = 0;
            loudest = Sound.NO_LEVEL;
            int result = visualizer.setEnabled(true);
            if (result != Visualizer.SUCCESS) throw new IllegalStateException("code " + result);
            wave = new byte[visualizer.getCaptureSize()];
            lastTick = SystemClock.elapsedRealtime();
            lastHeard = 0;
            linkError = null;
            try {
                link = new Link();
            } catch (IOException e) {
                linkError = "It can hear the music, but can't talk to Lantern Drift: " + e.getMessage();
            }
            running = true;
            handler.post(this::tick);
        } catch (RuntimeException e) {
            error = "This device won't share its sound: " + e.getMessage();
            stopSelf();
        }
    }

    private void tick() {
        if (visualizer == null) return;
        long now = SystemClock.elapsedRealtime();
        try {
            byte[] next = new byte[visualizer.getCaptureSize()];
            if (visualizer.getWaveForm(next) == Visualizer.SUCCESS) {
                int peak = Sound.NO_LEVEL;
                int rms = Sound.NO_LEVEL;
                if (measuring) {
                    Visualizer.MeasurementPeakRms level = new Visualizer.MeasurementPeakRms();
                    if (visualizer.getMeasurementPeakRms(level) == Visualizer.SUCCESS) {
                        peak = Math.max(Sound.NO_LEVEL, level.mPeak);
                        rms = Math.max(Sound.NO_LEVEL, level.mRms);
                    }
                }
                sound.read(next);
                boolean audible = !sound.silent || peak > -7000;
                if (audible) lastHeard = now;
                wave = sound.wave;
                rough = sound.rough;
                clipped = sound.clipped;
                if (rms > Sound.NO_LEVEL) {
                    quietest = Math.min(quietest, rms);
                    loudest = Math.max(loudest, rms);
                }
                loudness = rms > Sound.NO_LEVEL ? Math.max(0, Math.min(1, 1 + (rms - loudest) / 3000f)) : 0;
                byte[] packet = sound.packet(peak, rms, asPlayed);
                if (!sound.silent) scale(peak, next);
                if (now - lastReport > 500) {
                    lastReport = now;
                    describe(peak, rms, next);
                }
                if (link != null) {
                    link.send(packet);
                    pages = link.count();
                }
            }
        } catch (RuntimeException e) {
            error = "Lost the sound: " + e.getMessage();
            stopSelf();
            return;
        }
        hearing = lastHeard > 0 && now - lastHeard < 600;
        if (windowHidden) {
            hiddenMs += now - lastTick;
            if (hearing) hiddenHeardMs += now - lastTick;
        }
        lastTick = now;
        handler.postDelayed(this::tick, 16);
    }

    /** Picks the setting that keeps the most detail: whichever pins the fewest samples, then whichever suits the loudness. */
    private void scale(int peak, byte[] raw) {
        int mode = asPlayed ? 1 : 0;
        if (++settled < 6) return; // let the last change take effect
        pinnedIn[mode] = pinnedIn[mode] < 0 ? sound.pinned : pinnedIn[mode] + (sound.pinned - pinnedIn[mode]) * 0.05f;
        lastIn[mode] = raw;
        if (settled < 40) return;
        boolean want = asPlayed;
        if (pinnedIn[mode] > 0.12f) {
            // Overdriven. Try the other setting once, then stay with the better one.
            float there = pinnedIn[1 - mode];
            if (there < 0 || there < pinnedIn[mode] - 0.05f) want = !asPlayed;
        } else if (pinnedIn[1 - mode] <= 0.12f && peak > Sound.NO_LEVEL) {
            want = asPlayed ? peak > -3000 : peak > -2400;
        }
        if (want == asPlayed) return;
        if (visualizer.setScalingMode(want ? Visualizer.SCALING_MODE_AS_PLAYED : Visualizer.SCALING_MODE_NORMALIZED)
                == Visualizer.SUCCESS) asPlayed = want;
        settled = 0;
    }

    private static String snapshot(byte[] raw) {
        return raw == null ? "none" : android.util.Base64.encodeToString(raw, android.util.Base64.NO_WRAP);
    }

    /** Facts for working out problems. Goes nowhere unless you press Copy report. */
    private void describe(int peak, int rms, byte[] raw) {
        android.media.AudioManager audio = getSystemService(android.media.AudioManager.class);
        report = "Lantern Helper report\n" + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                + ", Android " + android.os.Build.VERSION.RELEASE + " (" + android.os.Build.VERSION.SDK_INT + ")"
                + "\nrate " + visualizer.getSamplingRate() / 1000 + " Hz, samples " + raw.length
                + ", " + (asPlayed ? "as played" : "normalized") + (sound.signed ? ", centered on 0" : "")
                + "\nlevel now: peak " + peak / 100f + " dB, average " + rms / 100f + " dB; range so far "
                + quietest / 100f + " to " + loudest / 100f + " dB"
                + "\nvolume " + audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) + " of "
                + audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                + "\nroughness " + sound.roughness + ", smoothed " + sound.smoothRoughness + (sound.rough ? ", too rough" : "")
                + "\npinned: normalized " + Math.round(pinnedIn[0] * 100) + "%, as played " + Math.round(pinnedIn[1] * 100) + "%"
                + "\nsnapshot, normalized: " + snapshot(lastIn[0])
                + "\nsnapshot, as played: " + snapshot(lastIn[1]);
    }

    private Notification notification() {
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Listening", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, ListenService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Lantern Helper is following the music")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Stop", stop).build())
                .build();
    }

    @Override
    public void onDestroy() {
        running = false;
        hearing = false;
        blocked = false;
        pages = 0;
        wave = null;
        if (thread != null) {
            handler.removeCallbacksAndMessages(null);
            handler.post(() -> {
                if (visualizer != null) visualizer.release();
                visualizer = null;
                if (record != null) record.release();
                record = null;
                if (projection != null) projection.stop();
                projection = null;
                if (link != null) link.close();
                link = null;
            });
            thread.quitSafely();
            thread = null;
        }
        super.onDestroy();
    }
}
