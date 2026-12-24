package com.quanye.quickbar;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class QuickBarService extends AccessibilityService {
    public static final String ACTION_PREVIEW = "com.quanye.quickbar.ACTION_PREVIEW";
    public static final String ACTION_REFRESH = "com.quanye.quickbar.ACTION_REFRESH";
    public static final String ACTION_STOP = "com.quanye.quickbar.ACTION_STOP";
    private static final String TAG = "QuickBar";

    private WindowManager wm;
    private View barView;
    private boolean showing;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();
            if (ACTION_PREVIEW.equals(action)) {
                showBar();
            } else if (ACTION_REFRESH.equals(action)) {
                rebuildBar();
            } else if (ACTION_STOP.equals(action)) {
                removeBarNow();
                Toast.makeText(QuickBarService.this, "快捷悬浮条已关闭", Toast.LENGTH_SHORT).show();
                disableSelf();
            }
        }
    };

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        IntentFilter f = new IntentFilter();
        f.addAction(ACTION_PREVIEW);
        f.addAction(ACTION_REFRESH);
        f.addAction(ACTION_STOP);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, f);
        }
        Log.i(TAG, "service connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence cs = event.getPackageName();
        if (cs == null) return;
        String pkg = cs.toString();
        if ("com.miui.voiceassist".equals(pkg) || "com.quanye.quickbar".equals(pkg)) {
            showBar();
        } else if (pkg.contains("inputmethod") || pkg.contains("wetype")) {
            // 输入法弹出时收起悬浮窗，露出小爱原生输入框，避免盖住键盘
            hideBarAnimated();
        } else {
            hideBarAnimated();
        }
    }

    @Override
    public void onInterrupt() {
        hideBarAnimated();
    }

    @Override
    public void onDestroy() {
        removeBarNow();
        try {
            unregisterReceiver(receiver);
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    private void rebuildBar() {
        removeBarNow();
        showBar();
    }

    private void removeBarNow() {
        View v = barView;
        barView = null;
        showing = false;
        if (v != null && wm != null) {
            try {
                v.animate().cancel();
                wm.removeViewImmediate(v);
            } catch (Throwable ignored) {
            }
        }
    }

    private void showBar() {
        if (wm == null || barView != null) return;
        try {
            FrameLayout wrapper = new FrameLayout(this);
            wrapper.setClipChildren(false);
            // 旧版小爱捷径是底部一整块深色弹窗：上面一排圆钮，下面连着输入框，下面全黑。
            // 这里把快捷按钮和仿输入栏画在同一个全宽底部面板里，圆角只留在顶部。
            GradientDrawable panel = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Color.parseColor("#FF262628"), Color.parseColor("#FF171719"), Color.parseColor("#FF0C0C0D")});
            panel.setShape(GradientDrawable.RECTANGLE);
            panel.setCornerRadii(new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0});
            panel.setStroke(Math.max(1, dp(1) / 2), Color.parseColor("#24FFFFFF"));
            wrapper.setBackground(panel);

            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER_HORIZONTAL);
            content.setPadding(dp(14), 0, dp(14), dp(14));
            wrapper.addView(content, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

            View handle = new View(this);
            GradientDrawable handleBg = new GradientDrawable();
            handleBg.setShape(GradientDrawable.RECTANGLE);
            handleBg.setColor(Color.parseColor("#55FFFFFF"));
            handleBg.setCornerRadius(dp(2));
            handle.setBackground(handleBg);
            LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(36), dp(4));
            handleLp.topMargin = dp(8);
            handleLp.bottomMargin = dp(10);
            content.addView(handle, handleLp);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            row.setClipChildren(false);
            content.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(68)));

            // 旧版是横向铺满整行的大圆钮；5 个按钮等宽平分整行，不再挤在中间
            for (int i = 1; i <= Prefs.SLOTS; i++) {
                final String label = Prefs.getLabel(this, i);
                final String pkg = Prefs.getPkg(this, i);
                FrameLayout cell = new FrameLayout(this);
                cell.setContentDescription(label);
                cell.setClickable(true);
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        launchApp(label, pkg);
                    }
                });
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(makeGlyph(pkg, label));
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setPadding(dp(17), dp(17), dp(17), dp(17));
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(Color.parseColor("#42FFFFFF"));
                bg.setStroke(Math.max(1, dp(1) / 2), Color.parseColor("#24FFFFFF"));
                iv.setBackground(bg);
                cell.addView(iv, new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
                LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, dp(68), 1f);
                row.addView(cell, cellLp);
            }

            // 仿旧版深色输入栏：左边圆角输入框，右边独立的圆形发送按钮
            LinearLayout inputRow = new LinearLayout(this);
            inputRow.setOrientation(LinearLayout.HORIZONTAL);
            inputRow.setGravity(Gravity.CENTER_VERTICAL);

            FrameLayout pill = new FrameLayout(this);
            GradientDrawable inputBg = new GradientDrawable();
            inputBg.setShape(GradientDrawable.RECTANGLE);
            inputBg.setCornerRadius(dp(27));
            inputBg.setColor(Color.parseColor("#3DFFFFFF"));
            inputBg.setStroke(Math.max(1, dp(1) / 2), Color.parseColor("#22FFFFFF"));
            pill.setBackground(inputBg);
            pill.setContentDescription("输入你想说的话");
            pill.setClickable(true);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openNativeInput();
                }
            });

            TextView hint = new TextView(this);
            hint.setText("输入你想说的话…");
            hint.setTextColor(Color.parseColor("#99FFFFFF"));
            hint.setTextSize(15f);
            hint.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            hint.setPadding(dp(20), 0, dp(20), 0);
            hint.setSingleLine(true);
            pill.addView(hint, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(0, dp(54), 1f);
            inputRow.addView(pill, pillLp);

            TextView arrow = new TextView(this);
            arrow.setText("↑");
            arrow.setTextColor(Color.WHITE);
            arrow.setTextSize(21f);
            arrow.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            arrow.setGravity(Gravity.CENTER);
            GradientDrawable arrowBg = new GradientDrawable();
            arrowBg.setShape(GradientDrawable.OVAL);
            arrowBg.setColor(Color.parseColor("#3DFFFFFF"));
            arrowBg.setStroke(Math.max(1, dp(1) / 2), Color.parseColor("#22FFFFFF"));
            arrow.setBackground(arrowBg);
            arrow.setContentDescription("输入你想说的话");
            arrow.setClickable(true);
            arrow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openNativeInput();
                }
            });
            LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(dp(46), dp(46));
            arrowLp.leftMargin = dp(10);
            inputRow.addView(arrow, arrowLp);

            LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
            inputLp.topMargin = dp(14);
            content.addView(inputRow, inputLp);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            // 作为一整块底部深色弹窗贴在屏幕底部，盖住原生快捷行与白色输入框
            lp.y = 0;
            wm.addView(wrapper, lp);
            barView = wrapper;
            showing = true;

            final int duration = animDuration();
            if (duration > 0) {
                wrapper.setAlpha(0f);
                wrapper.setTranslationY(dp(10));
                wrapper.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(duration)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
        } catch (Throwable t) {
            Log.e(TAG, "showBar failed", t);
            barView = null;
            showing = false;
        }
    }

    private void hideBarAnimated() {
        final View v = barView;
        if (v == null) return;
        barView = null;
        showing = false;
        v.animate().cancel();
        final int duration = animDuration();
        Log.i(TAG, "hide bar duration=" + duration);
        if (duration <= 0 || !v.isAttachedToWindow()) {
            removeViewSafely(v);
            return;
        }
        v.animate()
                .alpha(0f)
                .translationY(dp(10))
                .setDuration(duration)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        removeViewSafely(v);
                    }
                })
                .start();
    }

    private void removeViewSafely(View v) {
        if (v == null || wm == null) return;
        try {
            wm.removeViewImmediate(v);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 跟随系统「窗口动画缩放」：关闭动效（0）时直接出现/消失；
     * 开启时按缩放比例换算时长，和超级小爱关闭窗口的节奏保持一致。
     */
    private int animDuration() {
        try {
            float win = Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.WINDOW_ANIMATION_SCALE, 1f);
            float anim = Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            Log.i(TAG, "animation scale window=" + win + " animator=" + anim);
            if (win <= 0.01f || anim <= 0.01f) return 0;
            float scale = Math.min(win, anim);
            return Math.max(60, Math.min(600, Math.round(200f * scale)));
        } catch (Throwable t) {
            return 200;
        }
    }

    private void openNativeInput() {
        final int duration = animDuration();
        hideBarAnimated();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    int w;
                    int h;
                    if (Build.VERSION.SDK_INT >= 30) {
                        Rect bounds = wm.getMaximumWindowMetrics().getBounds();
                        w = bounds.width();
                        h = bounds.height();
                    } else {
                        w = getResources().getDisplayMetrics().widthPixels;
                        h = getResources().getDisplayMetrics().heightPixels;
                    }
                    Path path = new Path();
                    path.moveTo(w / 2f, h - dp(65));
                    GestureDescription.StrokeDescription stroke =
                            new GestureDescription.StrokeDescription(path, 0, 60);
                    GestureDescription gesture = new GestureDescription.Builder()
                            .addStroke(stroke).build();
                    dispatchGesture(gesture, null, null);
                } catch (Throwable t) {
                    Log.e(TAG, "openNativeInput failed", t);
                }
            }
        }, Math.max(350, duration + 350));
    }

    private Bitmap makeGlyph(String pkg, String label) {
        int size = 96;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);

        if ("com.android.vending".equals(pkg)) {
            Path path = new Path();
            path.moveTo(28, 16);
            path.lineTo(78, 48);
            path.lineTo(28, 80);
            path.close();
            c.drawPath(path, p);
        } else if ("cn.logical.pet".equals(pkg)) {
            // 爪印
            c.drawOval(new RectF(30, 48, 66, 80), p);
            c.drawCircle(22, 42, 9, p);
            c.drawCircle(37, 28, 9, p);
            c.drawCircle(59, 28, 9, p);
            c.drawCircle(74, 42, 9, p);
        } else if ("com.tencent.mm".equals(pkg)) {
            // 两个聊天气泡
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6f);
            c.drawRoundRect(new RectF(12, 22, 62, 58), 16, 16, p);
            c.drawRoundRect(new RectF(38, 42, 84, 76), 14, 14, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(26, 40, 3.2f, p);
            c.drawCircle(47, 40, 3.2f, p);
            c.drawCircle(51, 59, 2.8f, p);
            c.drawCircle(68, 59, 2.8f, p);
        } else if ("com.eg.android.AlipayGphone".equals(pkg)) {
            p.setTextSize(60f);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = p.getFontMetrics();
            float base = size / 2f - (fm.ascent + fm.descent) / 2f;
            c.drawText("支", size / 2f, base, p);
        } else if ("com.quanye.quicktiles".equals(pkg)) {
            // 四宫格
            float[] xs = {22, 52};
            float[] ys = {22, 52};
            for (float x : xs) {
                for (float y : ys) {
                    c.drawRoundRect(new RectF(x, y, x + 22, y + 22), 5, 5, p);
                }
            }
        } else {
            String ch = "•";
            if (label != null && !label.trim().isEmpty()) {
                ch = label.trim().substring(0, 1).toUpperCase();
            }
            p.setTextSize(52f);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = p.getFontMetrics();
            float base = size / 2f - (fm.ascent + fm.descent) / 2f;
            c.drawText(ch, size / 2f, base, p);
        }
        return bmp;
    }

    private void launchApp(String label, String pkg) {
        Intent it = getPackageManager().getLaunchIntentForPackage(pkg);
        if (it == null) {
            Toast.makeText(this, "没有找到「" + label + "」的启动入口", Toast.LENGTH_SHORT).show();
            return;
        }
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        hideBarAnimated();
        try {
            startActivity(it);
        } catch (Throwable t) {
            Toast.makeText(this, "启动「" + label + "」失败：" + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
