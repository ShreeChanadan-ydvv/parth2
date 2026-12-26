package com.chandan.parth;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    WebView web;
    SharedPreferences p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("p", 0);

        requestPermissions(new String[]{
            "android.permission.RECORD_AUDIO",
            "android.permission.POST_NOTIFICATIONS"
        }, 1);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(Color.parseColor("#0B0F1A"));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(12, 12, 12, 12);

        Button start = makeBtn("Bubble ON", "#1E88E5");
        Button stop = makeBtn("Stop", "#E53935");
        Button cfg = makeBtn("Bubble Key", "#37474F");

        bar.addView(start);
        bar.addView(stop);
        bar.addView(cfg);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest r) {
                runOnUiThread(() -> r.grant(r.getResources()));
            }
        });
        web.loadUrl("https://shreechanadan-ydvv.github.io/parth2/");

        root.addView(bar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        root.addView(web, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));
        setContentView(root);

        start.setOnClickListener(v -> {
            if (p.getString("key", "").trim().isEmpty()) {
                toast("Pehle Bubble Key daaliye");
                openConfig();
                return;
            }
            if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
                toast("Pehle mic permission dijiye");
                requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 1);
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                toast("Parth Bubble ko doosre apps ke upar dikhne dijiye");
                startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
                ));
                return;
            }
            startForegroundService(new Intent(this, Bubble.class));
            toast("Parth Bubble ON ho gaya");
        });

        stop.setOnClickListener(v -> {
            stopService(new Intent(this, Bubble.class));
            toast("Parth Bubble band ho gaya");
        });

        cfg.setOnClickListener(v -> openConfig());
    }

    Button makeBtn(String text, String hex) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(hex));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        lp.setMargins(6, 0, 6, 0);
        b.setLayoutParams(lp);
        return b;
    }

    void openConfig() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 24, 36, 12);

        EditText key = new EditText(this);
        key.setHint("Gemini API Key");
        key.setText(p.getString("key", ""));

        EditText model = new EditText(this);
        model.setHint("Model (e.g. gemini-2.5-flash)");
        model.setText(p.getString("model", "gemini-2.5-flash"));

        box.addView(key);
        box.addView(model);

        new AlertDialog.Builder(this)
            .setTitle("Bubble Settings")
            .setView(box)
            .setPositiveButton("Save", (d, w) -> {
                p.edit()
                    .putString("key", key.getText().toString().trim())
                    .putString("model", model.getText().toString().trim())
                    .apply();
                toast("Bubble settings save ho gayi");
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
