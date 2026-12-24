package com.quanye.quickbar;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String FILE = "quickbar";
    public static final int SLOTS = 5;

    public static final String[] DEFAULT_PKG = {
            "com.autonavi.minimap",
            "cn.logical.pet",
            "com.tencent.mm",
            "com.eg.android.AlipayGphone",
            "com.quanye.quicktiles"
    };
    public static final String[] DEFAULT_LABEL = {
            "高德地图",
            "云宠智能",
            "微信",
            "支付宝",
            "快捷磁贴"
    };

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getPkg(Context c, int slot) {
        String p = sp(c).getString("pkg_" + slot, DEFAULT_PKG[slot - 1]);
        if (slot == 1 && "com.android.vending".equals(p)) p = DEFAULT_PKG[0];
        return p;
    }

    public static String getLabel(Context c, int slot) {
        String l = sp(c).getString("label_" + slot, DEFAULT_LABEL[slot - 1]);
        if (slot == 1 && ("Play 商店".equals(l) || "com.android.vending".equals(l))) l = DEFAULT_LABEL[0];
        return l;
    }

    public static void saveSlot(Context c, int slot, String pkg, String label) {
        String p = pkg == null ? "" : pkg.trim();
        String l = label == null ? "" : label.trim();
        if (p.isEmpty()) {
            p = DEFAULT_PKG[slot - 1];
            if (l.isEmpty()) l = DEFAULT_LABEL[slot - 1];
        }
        if (l.isEmpty()) l = p;
        sp(c).edit().putString("pkg_" + slot, p).putString("label_" + slot, l).apply();
    }

    public static void reset(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (int i = 1; i <= SLOTS; i++) {
            e.remove("pkg_" + i).remove("label_" + i);
        }
        e.apply();
    }
}
