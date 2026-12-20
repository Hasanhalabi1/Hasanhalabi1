package com.kindmops.toolkit;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Random;

public class MainActivity extends Activity {
    private final int teal = Color.rgb(8, 127, 140);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private TextView status;
    private AimTargetView aimView;
    private TextView timerText, scoreText, hitText, missText;
    private Button startButton;
    private boolean sessionRunning = false;
    private int secondsLeft = 30, hits = 0, misses = 0;
    private long sessionStartedAt, reactionTotal = 0, lastTargetAt;
    private final Runnable timerTick = new Runnable() {
        @Override public void run() {
            if (!sessionRunning) return;
            secondsLeft--;
            updateAimStats();
            if (secondsLeft <= 0) finishAimSession();
            else handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    private void showHome() {
        sessionRunning = false;
        handler.removeCallbacks(timerTick);
        root = makeColumn();
        TextView title = text("أدوات التدريب للألعاب", 26, Color.rgb(20,45,50));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(8));
        root.addView(title, matchWrap());

        TextView desc = text("تطبيق مستقل للتدريب والمحاكاة وتحسين التحكم. لا يتصل باللعبة ولا يعدّل ملفاتها أو ذاكرتها.", 15, Color.DKGRAY);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(dp(8), dp(8), dp(8), dp(24));
        root.addView(desc, matchWrap());

        addButton(root, "مدرب سرعة التصويب", v -> showAimTrainer());
        addButton(root, "محاكاة ارتداد السلاح", v -> recoil());
        addButton(root, "معاينة تخطيط HUD", v -> showToast("معاينة تخطيط HUD قيد التطوير."));
        addButton(root, "رادار تدريبي تجريبي", v -> showToast("الرادار التدريبي الافتراضي قيد التطوير، ولا يقرأ بيانات المباريات."));
        status = text("قيمة المحاكاة: 63 / 100", 16, teal);
        status.setPadding(dp(8), dp(24), dp(8), dp(8));
        root.addView(status, matchWrap());
        setContentView(root);
    }

    private void showAimTrainer() {
        sessionRunning = false;
        handler.removeCallbacks(timerTick);
        root = makeColumn();

        TextView title = text("جلسة تدريب سرعة التصويب", 24, Color.rgb(20,45,50));
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView help = text("اضغط الدوائر التي تظهر داخل مساحة التدريب. مدة الجولة 30 ثانية.", 15, Color.DKGRAY);
        help.setGravity(Gravity.CENTER);
        help.setPadding(0, dp(8), 0, dp(12));
        root.addView(help, matchWrap());

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setGravity(Gravity.CENTER);
        timerText = stat("الوقت: 30");
        scoreText = stat("النقاط: 0");
        hitText = stat("إصابات: 0");
        missText = stat("إخفاقات: 0");
        stats.addView(timerText, new LinearLayout.LayoutParams(0, dp(48), 1));
        stats.addView(scoreText, new LinearLayout.LayoutParams(0, dp(48), 1));
        stats.addView(hitText, new LinearLayout.LayoutParams(0, dp(48), 1));
        stats.addView(missText, new LinearLayout.LayoutParams(0, dp(48), 1));
        root.addView(stats, matchWrap());

        aimView = new AimTargetView();
        LinearLayout.LayoutParams arenaParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        arenaParams.setMargins(0, dp(8), 0, dp(8));
        root.addView(aimView, arenaParams);

        startButton = new Button(this);
        startButton.setText("ابدأ جلسة التدريب");
        startButton.setAllCaps(false);
        startButton.setOnClickListener(v -> startAimSession());
        root.addView(startButton, matchWrap());

        addButton(root, "العودة للرئيسية", v -> showHome());
        setContentView(root);
        updateAimStats();
    }

    private void startAimSession() {
        hits = 0;
        misses = 0;
        reactionTotal = 0;
        secondsLeft = 30;
        sessionStartedAt = System.currentTimeMillis();
        sessionRunning = true;
        lastTargetAt = sessionStartedAt;
        aimView.nextTarget();
        aimView.invalidate();
        startButton.setText("الجلسة جارية...");
        startButton.setEnabled(false);
        updateAimStats();
        handler.removeCallbacks(timerTick);
        handler.postDelayed(timerTick, 1000);
    }

    private void finishAimSession() {
        sessionRunning = false;
        handler.removeCallbacks(timerTick);
        startButton.setEnabled(true);
        startButton.setText("إعادة الجلسة");
        int total = hits + misses;
        int accuracy = total == 0 ? 0 : (hits * 100 / total);
        long avg = hits == 0 ? 0 : reactionTotal / hits;
        TextView result = text("انتهت الجولة!  النقاط: " + hits + " | الدقة: " + accuracy + "% | متوسط الاستجابة: " + avg + " مللي ثانية", 16, teal);
        result.setGravity(Gravity.CENTER);
        result.setPadding(dp(4), dp(8), dp(4), dp(8));
        int insertAt = root.indexOfChild(startButton);
        root.addView(result, insertAt);
    }

    private void updateAimStats() {
        if (timerText == null) return;
        timerText.setText("الوقت: " + secondsLeft);
        scoreText.setText("النقاط: " + hits);
        hitText.setText("إصابات: " + hits);
        missText.setText("إخفاقات: " + misses);
    }

    private class AimTargetView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private float targetX, targetY;
        private float radius;
        private boolean targetReady = false;

        AimTargetView() {
            super(MainActivity.this);
            setBackgroundColor(Color.rgb(22, 35, 43));
            radius = dp( thirtySix() );
        }
        private int thirtySix() { return 36; }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            nextTarget();
        }

        void nextTarget() {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            targetX = radius + random.nextFloat() * Math.max(1, w - 2 * radius);
            targetY = radius + random.nextFloat() * Math.max(1, h - 2 * radius);
            targetReady = true;
            lastTargetAt = System.currentTimeMillis();
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!targetReady) nextTarget();
            paint.setColor(Color.rgb(42, 60, 68));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            for (int x = 0; x < getWidth(); x += dp(40)) canvas.drawLine(x, 0, x, getHeight(), paint);
            for (int y = 0; y < getHeight(); y += dp(40)) canvas.drawLine(0, y, getWidth(), y, paint);
            if (targetReady) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.rgb(255, 255, 255));
                canvas.drawCircle(targetX, targetY, radius, paint);
                paint.setColor(teal);
                canvas.drawCircle(targetX, targetY, radius * 0.78f, paint);
                paint.setColor(Color.WHITE);
                canvas.drawCircle(targetX, targetY, radius * 0.28f, paint);
            }
            paint.setColor(Color.LTGRAY);
            paint.setTextSize(dp(14));
            canvas.drawText(sessionRunning ? "اضغط الهدف" : "اضغط «ابدأ جلسة التدريب»", dp(12), dp(24), paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_DOWN) return true;
            if (!sessionRunning || !targetReady) return true;
            float dx = event.getX() - targetX;
            float dy = event.getY() - targetY;
            if ((dx * dx + dy * dy) <= radius * radius) {
                hits++;
                reactionTotal += Math.max(0, System.currentTimeMillis() - lastTargetAt);
                nextTarget();
            } else {
                misses++;
            }
            updateAimStats();
            return true;
        }
    }

    private void recoil() {
        root = makeColumn();
        TextView title = text("محاكاة ارتداد السلاح", 24, Color.rgb(20,45,50));
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());
        status = text("اسحب المؤشر لمشاهدة قيمة تدريب افتراضية.", 16, teal);
        root.addView(status, matchWrap());
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(35);
        root.addView(bar, matchWrap());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean u) {
                status.setText("قيمة المحاكاة: " + v + " / 100");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        addButton(root, "العودة للرئيسية", v -> showHome());
        setContentView(root);
    }

    private LinearLayout makeColumn() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(24), dp(16), dp(16));
        layout.setBackgroundColor(Color.rgb(242,248,249));
        layout.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return layout;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private TextView stat(String value) {
        TextView t = text(value, 12, teal);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void addButton(LinearLayout parent, String label, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));
        LinearLayout.LayoutParams p = matchWrap();
        p.setMargins(0, dp(8), 0, dp(8));
        parent.addView(b, p);
        b.setOnClickListener(listener);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showToast(String message) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
