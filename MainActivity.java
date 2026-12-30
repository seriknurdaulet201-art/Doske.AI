package com.doske.ai;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    private TextToSpeech tts;
    private static final int VOICE_REQUEST = 41;
    static { System.loadLibrary("doske_native"); }
    private native String nativeStatus();

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tts = new TextToSpeech(this, status -> { if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("kk", "KZ")); });
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "DoskeAndroid");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
        if (getIntent().getBooleanExtra("voice_now", false)) startVoice();
    }

    private void startVoice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "kk-KZ");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "DOSKE AI-ға сөйлеңіз");
        try { startActivityForResult(i, VOICE_REQUEST); }
        catch (Exception e) { speak("Дауыспен тану қызметі қолжетімсіз."); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VOICE_REQUEST && resultCode == RESULT_OK && data != null) {
            java.util.ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) {
                String q = r.get(0);
                if (webView != null) webView.evaluateJavascript("window.handleVoice(" + org.json.JSONObject.quote(q) + ")", null);
            }
        }
    }

    private void speak(String text) { if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "doske-reply"); }

    public class Bridge {
        @JavascriptInterface public String getNativeStatus() { return nativeStatus(); }
        @JavascriptInterface public void showMessage(String message) { runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show()); }
        @JavascriptInterface public void speak(String message) { runOnUiThread(() -> MainActivity.this.speak(message)); }
        @JavascriptInterface public void listen() { runOnUiThread(() -> startVoice()); }
        @JavascriptInterface public void enableFloating() {
            runOnUiThread(() -> {
                if (!android.provider.Settings.canDrawOverlays(MainActivity.this)) {
                    Intent s = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName())); startActivity(s);
                    Toast.makeText(MainActivity.this, "Басқа қолданбалардың үстінен көрсетуге рұқсат бер", Toast.LENGTH_LONG).show();
                } else { startService(new Intent(MainActivity.this, FloatingAvatarService.class)); Toast.makeText(MainActivity.this, "DOSKE экранға шығарылды", Toast.LENGTH_SHORT).show(); }
            });
        }
        @JavascriptInterface public void stopFloating() { stopService(new Intent(MainActivity.this, FloatingAvatarService.class)); }
    }

    @Override public void onBackPressed() { if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed(); }
    @Override protected void onDestroy() { if (tts != null) { tts.stop(); tts.shutdown(); } super.onDestroy(); }
}
