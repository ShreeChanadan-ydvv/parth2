package com.chandan.parth;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

public class Bubble extends Service {
  WindowManager wm; TextView dot; SpeechRecognizer sr; TextToSpeech tts;
  boolean call = false; int turn = 0;
  final Handler h = new Handler(Looper.getMainLooper());
  final JSONArray history = new JSONArray();

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public void onCreate() {
    super.onCreate();
    NotificationChannel c = new NotificationChannel("p", "Parth", NotificationManager.IMPORTANCE_LOW);
    getSystemService(NotificationManager.class).createNotificationChannel(c);
    startForeground(1, new Notification.Builder(this, "p").setContentTitle("Parth chalu hai")
      .setSmallIcon(android.R.drawable.ic_btn_speak_now).build());
    tts = new TextToSpeech(this, s -> {
      if (s != TextToSpeech.SUCCESS) return;
      tts.setLanguage(new Locale("hi", "IN"));
      tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
        public void onStart(String id) {}
        public void onDone(String id) { h.post(() -> listen()); }
        public void onError(String id) { h.post(() -> listen()); }
      });
    });
    sr = SpeechRecognizer.createSpeechRecognizer(this);
    sr.setRecognitionListener(new RecognitionListener() {
      public void onResults(Bundle r) {
        ArrayList<String> a = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (a == null || a.isEmpty()) again(); else ask(a.get(0));
      }
      public void onError(int e) {
        if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { end(); toast("Mic permission chahiye"); }
        else again();
      }
      public void onReadyForSpeech(Bundle b) {}
      public void onBeginningOfSpeech() {}
      public void onRmsChanged(float v) {}
      public void onBufferReceived(byte[] b) {}
      public void onEndOfSpeech() {}
      public void onPartialResults(Bundle b) {}
      public void onEvent(int t, Bundle b) {}
    });
    addBubble();
  }

  void addBubble() {
    wm = getSystemService(WindowManager.class);
    dot = new TextView(this);
    dot.setText("P"); dot.setTextSize(24); dot.setGravity(Gravity.CENTER); dot.setTextColor(Color.BLACK);
    color("#FFD257");
    int size = (int) (60 * getResources().getDisplayMetrics().density);
    WindowManager.LayoutParams lp = new WindowManager.LayoutParams(size, size,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, -3);
    lp.gravity = Gravity.TOP | Gravity.LEFT; lp.y = 300;
    dot.setOnTouchListener(new View.OnTouchListener() {
      float x, y; int sx, sy; boolean moved;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { x = e.getRawX(); y = e.getRawY(); sx = lp.x; sy = lp.y; moved = false; }
        else if (e.getAction() == MotionEvent.ACTION_MOVE) {
          if (Math.abs(e.getRawX() - x) + Math.abs(e.getRawY() - y) > 20) moved = true;
          if (moved) { lp.x = sx + (int) (e.getRawX() - x); lp.y = sy + (int) (e.getRawY() - y); wm.updateViewLayout(dot, lp); }
        } else if (e.getAction() == MotionEvent.ACTION_UP && !moved) { if (call) end(); else { call = true; listen(); } }
        return true;
      }
    });
    wm.addView(dot, lp);
  }

  void color(String c) { GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(Color.parseColor(c)); dot.setBackground(g); }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
  void end() { call = false; turn++; sr.cancel(); tts.stop(); color("#FFD257"); }
  void again() { if (call) h.postDelayed(() -> listen(), 700); }

  void listen() {
    if (!call) return;
    color("#3DDC84");
    sr.cancel();
    sr.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN"));
  }

  void ask(String q) {
    color("#4FA8FF");
    SharedPreferences p = getSharedPreferences("p", 0);
    final int mine = ++turn;
    new Thread(() -> {
      String answer; boolean ok = false;
      try {
        JSONObject user = msg("user", q);
        JSONArray all = new JSONArray(history.toString()).put(user);
        JSONObject body = new JSONObject().put("contents", all).put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(
          new JSONObject().put("text", "Tum Parth ho, exam preparation ke mentor. User ko Sir kaho. Hinglish mein 2-3 chhote vakya, bina symbols. Pakka na ho to saaf batao."))));
        HttpURLConnection c = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/v1beta/models/" + p.getString("model", "") + ":generateContent").openConnection();
        c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(20000); c.setReadTimeout(40000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("x-goog-api-key", p.getString("key", ""));
        c.getOutputStream().write(body.toString().getBytes("UTF-8"));
        if (c.getResponseCode() != 200) throw new IOException("Gemini error " + c.getResponseCode());
        Scanner s = new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A");
        JSONArray parts = new JSONObject(s.next()).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) out.append(parts.getJSONObject(i).optString("text"));
        answer = out.toString().replaceAll("[*#_`]", ""); ok = true;
        history.put(user).put(msg("model", answer));
        while (history.length() > 10) history.remove(0);
      } catch (Exception e) { answer = e.getMessage(); }
      final String a = answer; final boolean good = ok;
      h.post(() -> {
        if (!call || mine != turn) return;
        if (!good) { end(); toast("Jawab nahi aaya: " + a); return; }
        color("#FF8A3D");
        tts.speak(a, TextToSpeech.QUEUE_FLUSH, null, "a");
      });
    }).start();
  }

  JSONObject msg(String role, String text) throws JSONException {
    return new JSONObject().put("role", role).put("parts", new JSONArray().put(new JSONObject().put("text", text)));
  }

  @Override public void onDestroy() {
    call = false; sr.destroy(); tts.shutdown(); wm.removeView(dot);
    super.onDestroy();
  }
}
