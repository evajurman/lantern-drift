package io.github.evajurman.lanternhelper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.audiofx.Visualizer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;

import java.io.IOException;

/**
 * Watches the shape of whatever sound the device is playing.
 * Nothing is recorded or saved, and nothing leaves the device: only the newest snapshot is kept, in memory,
 * and {@link Link} hands it to Lantern Drift when that page is open here.
 */
public class ListenService extends Service {
    static final String STOP = "stop";
    private static final String CHANNEL = "listening";

    // Read by the window. Written only by this service.
    static volatile boolean running;
    static volatile String error;
    static volatile byte[] wave;
    static volatile boolean hearing;
    static volatile int pages;
    static volatile String linkError;

    // How it went while the window was hidden, which is what XR does to it.
    static volatile boolean windowHidden;
    static volatile long hiddenMs;
    static volatile long hiddenHeardMs;

    private HandlerThread thread;
    private Handler handler;
    private Visualizer visualizer;
    private Link link;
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
        try {
            startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } catch (RuntimeException e) {
            error = "Android refused to let it run in the background: " + e.getMessage();
            stopSelf();
            return START_NOT_STICKY;
        }
        thread = new HandlerThread("listen");
        thread.start();
        handler = new Handler(thread.getLooper());
        handler.post(this::open);
        return START_NOT_STICKY;
    }

    private void open() {
        try {
            visualizer = new Visualizer(0); // 0 means everything the device is playing
            visualizer.setEnabled(false);
            visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]);
            visualizer.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED); // same picture at any volume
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
                int peak = 0;
                for (byte b : next) peak = Math.max(peak, Math.abs((b & 0xff) - 128));
                if (peak > 2) lastHeard = now;
                wave = next;
                if (link != null) {
                    link.send(next);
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
        pages = 0;
        wave = null;
        if (thread != null) {
            handler.removeCallbacksAndMessages(null);
            handler.post(() -> {
                if (visualizer != null) visualizer.release();
                visualizer = null;
                if (link != null) link.close();
                link = null;
            });
            thread.quitSafely();
            thread = null;
        }
        super.onDestroy();
    }
}
