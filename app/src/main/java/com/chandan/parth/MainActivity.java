package com.chandan.parth;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = getSharedPreferences("p", 0);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(48, 120, 48, 48);
    EditText key = new EditText(this);
    key.setHint("Gemini API key"); key.setInputType(129); key.setText(p.getString("key", ""));
    EditText model = new EditText(this);
    model.setHint("Model"); model.setText(p.getString("model", "gemini-3.8-flash"));
    Button start = new Button(this); start.setText("Bubble chalu karo");
    Button stop = new Button(this); stop.setText("Bubble band karo");
    l.addView(key); l.addView(model); l.addView(start); l.addView(stop);
    setContentView(l);
    requestPermissions(new String[]{"android.permission.RECORD_AUDIO", "android.permission.POST_NOTIFICATIONS"}, 1);
    start.setOnClickListener(v -> {
      p.edit().putString("key", key.getText().toString().trim()).putString("model", model.getText().toString().trim()).apply();
      if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) { toast("Pehle mic permission dijiye"); return; }
      if (!Settings.canDrawOverlays(this)) {
        toast("Parth Bubble ko doosre apps ke upar dikhne dijiye");
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        return;
      }
      startForegroundService(new Intent(this, Bubble.class));
      moveTaskToBack(true);
    });
    stop.setOnClickListener(v -> stopService(new Intent(this, Bubble.class)));
  }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
