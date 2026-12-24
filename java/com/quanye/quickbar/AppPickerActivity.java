package com.quanye.quickbar;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AppPickerActivity extends Activity {
    private static class Item {
        String label;
        String pkg;
        android.graphics.drawable.Drawable icon;
    }

    private final List<Item> all = new ArrayList<>();
    private final List<Item> shown = new ArrayList<>();
    private BaseAdapter adapter;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        EditText search = new EditText(this);
        search.setHint("搜索应用名或包名");
        search.setSingleLine(true);
        search.setTextSize(16);
        search.setPadding(dp(16), dp(10), dp(16), dp(10));
        root.addView(search, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ListView list = new ListView(this);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        loadApps();
        shown.addAll(all);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return shown.size(); }
            @Override public Object getItem(int position) { return shown.get(position); }
            @Override public long getItemId(int position) { return position; }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                Item it = shown.get(position);
                LinearLayout row = new LinearLayout(AppPickerActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(10), dp(16), dp(10));

                ImageView iv = new ImageView(AppPickerActivity.this);
                iv.setImageDrawable(it.icon);
                row.addView(iv, new LinearLayout.LayoutParams(dp(42), dp(42)));

                LinearLayout texts = new LinearLayout(AppPickerActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.leftMargin = dp(12);
                row.addView(texts, tlp);

                TextView name = new TextView(AppPickerActivity.this);
                name.setText(it.label);
                name.setTextSize(16);
                name.setTextColor(Color.rgb(32, 33, 36));
                texts.addView(name);

                TextView pkg = new TextView(AppPickerActivity.this);
                pkg.setText(it.pkg);
                pkg.setTextSize(12);
                pkg.setTextColor(Color.rgb(130, 134, 139));
                texts.addView(pkg);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Item it = shown.get(position);
                Intent data = new Intent();
                data.putExtra("pkg", it.pkg);
                data.putExtra("label", it.label);
                setResult(RESULT_OK, data);
                finish();
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s == null ? "" : s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
        for (ResolveInfo ri : list) {
            if (ri.activityInfo == null || ri.activityInfo.packageName == null) continue;
            Item it = new Item();
            it.pkg = ri.activityInfo.packageName;
            CharSequence cs = ri.loadLabel(pm);
            it.label = cs == null ? it.pkg : cs.toString();
            it.icon = ri.loadIcon(pm);
            boolean dup = false;
            for (Item old : all) {
                if (old.pkg.equals(it.pkg)) { dup = true; break; }
            }
            if (!dup) all.add(it);
        }
        Collections.sort(all, new Comparator<Item>() {
            @Override public int compare(Item a, Item b) { return a.label.compareToIgnoreCase(b.label); }
        });
    }

    private void filter(String q) {
        shown.clear();
        String key = q.trim().toLowerCase();
        if (key.isEmpty()) {
            shown.addAll(all);
        } else {
            for (Item it : all) {
                if (it.label.toLowerCase().contains(key) || it.pkg.toLowerCase().contains(key)) { shown.add(it); }
            }
        }
        adapter.notifyDataSetChanged();
    }
}
