package com.example.locker;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String PIN = "2113";
    private final StringBuilder entry = new StringBuilder();
    private int tries = 0;
    private int secondsLeft = 71 * 3600 + 59 * 60 + 58;

    private LinearLayout dots;
    private TextView msg, timer, progress;
    private View root;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        root = findViewById(R.id.root);
        dots = findViewById(R.id.dots);
        msg = findViewById(R.id.msg);
        timer = findViewById(R.id.timer);
        progress = findViewById(R.id.progress);

        for (int i = 0; i < 4; i++) {
            View d = new View(this);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(11), dp(11));
            p.setMargins(dp(6), 0, dp(6), 0);
            d.setLayoutParams(p);
            d.setBackgroundResource(R.drawable.dot_off);
            dots.addView(d);
        }

        buildPad();
        startTimer();
        goImmersive();
    }

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private void buildPad() {
        GridLayout pad = findViewById(R.id.pad);
        String[] keys = {"1","2","3","4","5","6","7","8","9","CLR","0","DEL"};
        for (String k : keys) {
            Button btn = new Button(this);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = dp(62);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            btn.setLayoutParams(lp);
            btn.setText(k.equals("CLR") ? "clear" : k.equals("DEL") ? "⌫" : k);
            btn.setTextSize(18);
            btn.setTextColor(k.equals("CLR") || k.equals("DEL") ? 0xFF8B8B95 : 0xFFF2F2F5);
            btn.setBackgroundResource(R.drawable.key_bg);
            btn.setOnClickListener(v -> onKey(k));
            pad.addView(btn);
        }
    }

    private void onKey(String k) {
        if (k.equals("DEL")) { if (entry.length() > 0) entry.deleteCharAt(entry.length() - 1); paint(); return; }
        if (k.equals("CLR")) { entry.setLength(0); paint(); return; }
        if (entry.length() >= 4) return;
        entry.append(k);
        paint();
        if (entry.length() == 4) h.postDelayed(this::check, 150);
    }

    private void paint() {
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackgroundResource(
                    i < entry.length() ? R.drawable.dot_on : R.drawable.dot_off);
        }
    }

    private void check() {
        if (entry.toString().equals(PIN)) { unlock(); return; }
        tries++;
        root.startAnimation(android.view.animation.AnimationUtils
                .loadAnimation(this, R.anim.shake));
        for (int i = 0; i < dots.getChildCount(); i++)
            dots.getChildAt(i).setBackgroundResource(R.drawable.dot_on);
        msg.setTextColor(0xFFEF4444);
        msg.setText("Wrong PIN — attempt " + tries);
        h.postDelayed(() -> {
            entry.setLength(0);
            paint();
            msg.setTextColor(0xFF6F6F7A);
            msg.setText("Enter your 4-digit unlock PIN");
        }, 700);
    }

    private void unlock() {
        progress.setVisibility(View.VISIBLE);
        msg.setTextColor(0xFF22C55E);
        msg.setText("PIN accepted — decrypting files…");
        final int[] pct = {0};
        Runnable r = new Runnable() {
            @Override public void run() {
                pct[0] += 7;
                if (pct[0] >= 100) {
                    progress.setText("Decrypting… 100%");
                    h.postDelayed(() -> {
                        msg.setTextColor(0xFF22C55E);
                        msg.setText("Device unlocked. All files restored.");
                        progress.setVisibility(View.GONE);
                        findViewById(R.id.pad).setVisibility(View.GONE);
                    }, 600);
                    return;
                }
                progress.setText("Decrypting… " + pct[0] + "%");
                h.postDelayed(this, 90);
            }
        };
        h.post(r);
    }

    private void startTimer() {
        h.postDelayed(new Runnable() {
            @Override public void run() {
                if (secondsLeft > 0) secondsLeft--;
                timer.setText(String.format("%02d:%02d:%02d",
                        secondsLeft / 3600, (secondsLeft % 3600) / 60, secondsLeft % 60));
                h.postDelayed(this, 1000);
            }
        }, 1000);
    }

    private void goImmersive() {
        View v = getWindow().getDecorView();
        v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) goImmersive();
    }

    // back button does nothing — the screen stays locked
    @Override public void onBackPressed() { }

    @Override protected void onPause() {
        super.onPause();
        if (Build.VERSION.SDK_INT >= 28) {
            // relaunch itself on top when the user swipes away
            h.postDelayed(() -> {
                if (!isFinishing()) startActivity(getIntent());
            }, 400);
        }
    }
}