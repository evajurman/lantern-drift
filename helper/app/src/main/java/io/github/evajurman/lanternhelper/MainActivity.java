package io.github.evajurman.lanternhelper;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.media.AudioManager;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shows whether the music can be heard, and whether Lantern Drift is following it. */
public class MainActivity extends Activity {
    private static final int INK = Color.rgb(247, 236, 228);
    private static final int DIM = Color.rgb(196, 174, 176);
    private static final int HOT = Color.rgb(255, 143, 107);

    private TextView answer;
    private TextView detail;
    private TextView hidden;
    private Button button;
    private Button copy;
    private Button older;
    private boolean useOlder;
    private boolean refused;
    private WaveView waveView;
    private AudioManager audio;
    private boolean showing;
    private boolean denied;
    private boolean stepBack; // opened by Lantern Drift: once it is listening, get out of the way
    private long listeningSince;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        audio = getSystemService(AudioManager.class);
        int pad = dp(24);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(33, 22, 27));
        page.setPadding(pad, pad * 2, pad, pad);

        answer = text(page, 28, INK);
        detail = text(page, 17, DIM);
        waveView = new WaveView(this);
        page.addView(waveView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        hidden = text(page, 17, INK);
        button = new Button(this);
        button.setAllCaps(false);
        button.setTextSize(18);
        button.setOnClickListener(v -> {
            useOlder = false;
            toggle();
        });
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        wide.topMargin = dp(16);
        page.addView(button, wide);
        copy = new Button(this);
        copy.setAllCaps(false);
        copy.setTextSize(16);
        copy.setText("Copy report");
        copy.setOnClickListener(v -> {
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(
                    android.content.ClipData.newPlainText("Lantern Helper report", ListenService.report));
            copy.setText("Copied. Paste it into the chat");
        });
        page.addView(copy, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        older = new Button(this);
        older.setAllCaps(false);
        older.setTextSize(16);
        older.setText("Use the older method");
        older.setOnClickListener(v -> {
            useOlder = true;
            toggle();
        });
        page.addView(older, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
        setContentView(page);
        if (state == null) fromPage(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        fromPage(intent);
    }

    /** Lantern Drift opens lanterndrift://listen when Device sound can't find this app running. */
    private void fromPage(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())
                || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return;
        stepBack = true;
        listeningSince = 0;
        if (ListenService.running) return;
        denied = false;
        refused = false;
        ListenService.error = null;
        useOlder = false;
        toggle();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView text(LinearLayout page, int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        t.setPadding(0, 0, 0, dp(10));
        page.addView(t);
        return t;
    }

    private void toggle() {
        if (ListenService.running) {
            stopService(new Intent(this, ListenService.class));
        } else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            listen();
        } else {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void listen() {
        denied = false;
        ListenService.hiddenMs = 0;
        ListenService.hiddenHeardMs = 0;
        refused = false;
        if (useOlder) {
            startForegroundService(new Intent(this, ListenService.class));
            return;
        }
        // Android only shares sound together with the screen, so it asks about both. Only the sound is ever read.
        MediaProjectionManager sharing = getSystemService(MediaProjectionManager.class);
        startActivityForResult(Build.VERSION.SDK_INT >= 34
                ? sharing.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
                : sharing.createScreenCaptureIntent(), 2);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 2) return;
        refused = result != RESULT_OK || data == null;
        if (!refused) startForegroundService(new Intent(this, ListenService.class)
                .putExtra(ListenService.CODE, result).putExtra(ListenService.DATA, data));
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen();
        else denied = true;
    }

    @Override
    protected void onStart() {
        super.onStart();
        ListenService.windowHidden = false;
        showing = true;
        waveView.postOnAnimation(this::refresh);
    }

    @Override
    protected void onStop() {
        showing = false;
        ListenService.hiddenMs = 0; // count only the latest time away
        ListenService.hiddenHeardMs = 0;
        ListenService.windowHidden = true;
        super.onStop();
    }

    private void refresh() {
        if (!showing) return;
        boolean playing = audio.isMusicActive();
        if (stepBack && (denied || refused || ListenService.error != null)) stepBack = false; // stay, and say what went wrong
        if (stepBack && ListenService.running) {
            long now = android.os.SystemClock.elapsedRealtime();
            if (listeningSince == 0) listeningSince = now;
            // long enough for Android to accept the listening service, and for the page to connect if it can
            if (now - listeningSince > (ListenService.pages > 0 ? 700 : 2500)) {
                stepBack = false;
                moveTaskToBack(true);
            }
        }
        if (denied) {
            set(answer, "Permission needed");
            set(detail, "Android calls it recording audio. This app only looks at the shape of the sound, keeps nothing, and passes it only to Lantern Drift on this device.");
        } else if (refused && !ListenService.running) {
            set(answer, "Sharing was turned down");
            set(detail, "Android asks about the whole screen, but this app only reads the sound. Press Start listening to try again.");
        } else if (ListenService.error != null) {
            set(answer, "It didn't work");
            set(detail, ListenService.error);
        } else if (!ListenService.running) {
            set(answer, "Ready when you are");
            set(detail, "Press Start listening. Android will ask to share or record your screen: that is how it hands over sound. This app never looks at the picture.");
        } else if (ListenService.linkError != null) {
            set(answer, "Not connected");
            set(detail, ListenService.linkError);
        } else if (ListenService.blocked) {
            set(answer, "This music app keeps its sound private");
            set(detail, "Android won't pass on sound from the app that is playing. Try another music app, or music in Chrome.");
        } else if (ListenService.pages > 0) {
            set(answer, "Lantern Drift is connected");
            set(detail, ListenService.hearing ? "It's following the music. You can leave this running and go into XR."
                    : "Start some music in another app.");
        } else if (ListenService.hearing) {
            set(answer, "It can hear the music");
            set(detail, "Now open Lantern Drift in Chrome on this device and press Device sound.");
        } else if (playing) {
            set(answer, "Music is playing, but it can't hear it");
            set(detail, "This device or that app isn't sharing its sound. Try another music app to tell which.");
        } else {
            set(answer, "Listening, but nothing is playing");
            set(detail, "Start some music in another app.");
        }
        long away = ListenService.hiddenMs / 1000;
        set(hidden, away < 3 ? "" : "While this window was hidden: heard sound for "
                + ListenService.hiddenHeardMs / 1000 + " of " + away + " seconds");
        set(button, ListenService.running ? "Stop" : "Start listening");
        copy.setVisibility(ListenService.running ? View.VISIBLE : View.GONE);
        older.setVisibility(ListenService.running ? View.GONE : View.VISIBLE);
        if (ListenService.running && ListenService.hearing && ListenService.rough) {
            set(detail, "The shape of the sound is coming through as static, so the visuals will follow its loudness instead. Copy report will help fix this.");
        }
        waveView.invalidate();
        waveView.postOnAnimation(this::refresh);
    }

    private static void set(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    /** Draws the newest snapshot of the sound. */
    private static class WaveView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        WaveView(Context context) {
            super(context);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(HOT);
            paint.setStrokeWidth(3 * context.getResources().getDisplayMetrics().density);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            byte[] w = ListenService.wave;
            float width = getWidth();
            float mid = getHeight() / 2f;
            path.reset();
            if (w == null || w.length < 2) {
                path.moveTo(0, mid);
                path.lineTo(width, mid);
            } else {
                float smooth = 0;
                for (int i = 0; i < w.length; i++) {
                    smooth += ((w[i] & 0xff) - 128 - smooth) * (ListenService.clipped ? 0.06f : 0.25f);
                    float x = width * i / (w.length - 1);
                    float y = mid - smooth / 128f * mid * 0.8f;
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
            }
            canvas.drawPath(path, paint);
            canvas.drawLine(0, getHeight() - 8, width * ListenService.loudness, getHeight() - 8, paint); // how loud it is
        }
    }
}
