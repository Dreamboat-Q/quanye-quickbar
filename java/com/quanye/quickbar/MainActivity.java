package com.quanye.quickbar;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int BLUE = Color.rgb(26, 115, 232);
    private static final int GREY = Color.rgb(95, 99, 104);
    private static final int REQ_PICK = 1001;

    private TextView statusView;
    private final EditText[] labelEdits = new EditText[Prefs.SLOTS];
    private final EditText[] pkgEdits = new EditText[Prefs.SLOTS];
    private int pickingSlot = -1;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(247, 248, 250));
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(24), dp(18), dp(30));
        scroll.addView(content);
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("快捷悬浮条");
        title.setTextSize(23);
        title.setTextColor(Color.rgb(32, 33, 36));
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        content.addView(title);

        TextView intro = new TextView(this);
        intro.setText("做成以前「小爱捷径」那种样式：\n\n"
                + "• 超级小爱打开时，在输入框上方出现一排 5 个深色圆形按钮，白色图标、不写文字。\n"
                + "• 位置正好盖住原本那排固定按钮（快速 / 小爱陪伴 / 随心修图 / 翻译），输入框仍能正常用。\n"
                + "• 点按钮打开对应 App；离开小爱时跟着系统窗口动效一起淡出，系统关闭窗口动效时就不做动画。\n"
                + "• 5 个按钮都可以换成别的 App：点下面的「从已安装应用选择」。\n"
                + "• 不读取屏幕内容，不联网，没有常驻通知。");
        intro.setTextSize(15);
        intro.setTextColor(GREY);
        intro.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = dp(10);
        content.addView(intro, ilp);

        statusView = new TextView(this);
        statusView.setTextSize(16);
        statusView.setTextColor(Color.rgb(32, 33, 36));
        statusView.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(14);
        content.addView(statusView, slp);

        addButton(content, "去超级小爱看看效果", BLUE, Color.WHITE, new View.OnClickListener() {
            @Override public void onClick(View v) { openXiaoAi(); }
        });
        addButton(content, "打开无障碍设置", Color.rgb(232, 234, 237), Color.rgb(32, 33, 36), new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        });
        addButton(content, "刷新状态", Color.rgb(232, 234, 237), Color.rgb(32, 33, 36), new View.OnClickListener() {
            @Override public void onClick(View v) { updateStatus(); }
        });
        addButton(content, "关闭无障碍悬浮条", Color.rgb(255, 235, 238), Color.rgb(183, 28, 28), new View.OnClickListener() {
            @Override public void onClick(View v) {
                sendBroadcast(new Intent(QuickBarService.ACTION_STOP).setPackage(getPackageName()));
                new Handler().postDelayed(new Runnable() { @Override public void run() { updateStatus(); } }, 500);
            }
        });

        TextView section = new TextView(this);
        section.setText("5 个按钮（点选后可立即换成别的 App）");
        section.setTextSize(17);
        section.setTextColor(Color.rgb(32, 33, 36));
        section.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams seclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        seclp.topMargin = dp(22);
        content.addView(section, seclp);

        for (int i = 0; i < Prefs.SLOTS; i++) addSlotCard(content, i);

        addButton(content, "保存并刷新悬浮条", BLUE, Color.WHITE, new View.OnClickListener() {
            @Override public void onClick(View v) { saveAll(); }
        });
        addButton(content, "恢复默认 5 个按钮", Color.rgb(232, 234, 237), Color.rgb(32, 33, 36), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Prefs.reset(MainActivity.this);
                loadSlots();
                sendRefresh();
                Toast.makeText(MainActivity.this, "已恢复默认", Toast.LENGTH_SHORT).show();
            }
        });

        TextView footer = new TextView(this);
        footer.setText("关闭方法：点上面的红色按钮，或到「设置 → 无障碍 → 已下载的应用 → 快捷悬浮条」里关闭。");
        footer.setTextSize(13);
        footer.setTextColor(Color.rgb(128, 134, 139));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(14);
        content.addView(footer, flp);

        loadSlots();
    }

    private void addSlotCard(LinearLayout parent, final int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(Color.WHITE, 12));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(10);
        parent.addView(card, clp);

        TextView tv = new TextView(this);
        tv.setText("按钮 " + (index + 1));
        tv.setTextSize(15);
        tv.setTextColor(Color.rgb(32, 33, 36));
        tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.addView(tv);

        EditText label = new EditText(this);
        label.setHint("显示名称（用作图标和启动提示）");
        label.setTextSize(15);
        label.setSingleLine(true);
        label.setInputType(InputType.TYPE_CLASS_TEXT);
        label.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp1.topMargin = dp(4);
        card.addView(label, lp1);
        labelEdits[index] = label;

        EditText pkg = new EditText(this);
        pkg.setHint("包名，例如 com.tencent.mm");
        pkg.setTextSize(14);
        pkg.setSingleLine(true);
        pkg.setInputType(InputType.TYPE_CLASS_TEXT);
        card.addView(pkg, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pkgEdits[index] = pkg;

        Button pick = new Button(this);
        pick.setText("从已安装应用选择");
        pick.setAllCaps(false);
        pick.setTextSize(14);
        pick.setTextColor(BLUE);
        pick.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(232, 241, 255)));
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        lp3.topMargin = dp(4);
        card.addView(pick, lp3);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                pickingSlot = index;
                startActivityForResult(new Intent(MainActivity.this, AppPickerActivity.class), REQ_PICK);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data != null && pickingSlot >= 0) {
            String pkg = data.getStringExtra("pkg");
            String label = data.getStringExtra("label");
            if (pkg != null) pkgEdits[pickingSlot].setText(pkg);
            if (label != null) labelEdits[pickingSlot].setText(label);
            Prefs.saveSlot(this, pickingSlot + 1, pkgEdits[pickingSlot].getText().toString(), labelEdits[pickingSlot].getText().toString());
            pickingSlot = -1;
            sendRefresh();
        } else {
            pickingSlot = -1;
        }
    }

    private void loadSlots() {
        for (int i = 0; i < Prefs.SLOTS; i++) {
            labelEdits[i].setText(Prefs.getLabel(this, i + 1));
            pkgEdits[i].setText(Prefs.getPkg(this, i + 1));
        }
    }

    private void saveAll() {
        for (int i = 0; i < Prefs.SLOTS; i++) {
            Prefs.saveSlot(this, i + 1, pkgEdits[i].getText().toString(), labelEdits[i].getText().toString());
        }
        loadSlots();
        sendRefresh();
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
    }

    private void sendRefresh() {
        if (isServiceEnabled()) sendBroadcast(new Intent(QuickBarService.ACTION_REFRESH).setPackage(getPackageName()));
    }

    private void openXiaoAi() {
        Intent it = new Intent();
        it.setComponent(new ComponentName("com.miui.voiceassist", "com.xiaomi.voiceassistant.MainActivity"));
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(it); } catch (Throwable t) {
            Intent fallback = getPackageManager().getLaunchIntentForPackage("com.miui.voiceassist");
            if (fallback != null) { fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(fallback); }
        }
    }

    private void addButton(LinearLayout parent, String text, int bg, int fg, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(fg);
        b.setBackgroundTintList(ColorStateList.valueOf(bg));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(10);
        parent.addView(b, lp);
        b.setOnClickListener(l);
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String full = getPackageName() + "/" + QuickBarService.class.getName();
        String shortName = getPackageName() + "/.QuickBarService";
        for (String s : enabled.split(":")) {
            if (s.equalsIgnoreCase(full) || s.equalsIgnoreCase(shortName)) return true;
        }
        return false;
    }

    private void updateStatus() {
        boolean on = isServiceEnabled();
        statusView.setText(on ? "无障碍服务：已开启 ✅" : "无障碍服务：未开启 ❌");
        statusView.setBackground(rounded(on ? Color.rgb(232, 245, 233) : Color.rgb(255, 243, 224), 10));
        statusView.setTextColor(on ? Color.rgb(27, 94, 32) : Color.rgb(230, 81, 0));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
        if (isServiceEnabled() && pickingSlot < 0) sendBroadcast(new Intent(QuickBarService.ACTION_PREVIEW).setPackage(getPackageName()));
    }
}
