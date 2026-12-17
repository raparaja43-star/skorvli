package com.voliskor.app;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ready;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(0xFF0F172A);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (ready) notifyVoicesReady();
            }
        });
        web.addJavascriptInterface(new TtsBridge(), "AndroidTTS");
        web.loadUrl("file:///android_asset/index.html");

        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS) {
                notifyTtsUnavailable();
                return;
            }
            TextToSpeech engine = tts;
            if (engine == null) return;
            engine.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String id) {
                    sendEvent(id, "start");
                }

                @Override
                public void onDone(String id) {
                    sendEvent(id, "end");
                }

                @Override
                public void onError(String id) {
                    sendEvent(id, "error");
                }

                @Override
                public void onStop(String id, boolean interrupted) {
                    sendEvent(id, "end");
                }
            });
            ready = true;
            notifyVoicesReady();
        });
    }

    private void runJavascript(String code) {
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript(code, null);
        });
    }

    private void notifyVoicesReady() {
        runJavascript("window.__ttsVoices && window.__ttsVoices()");
    }

    private void notifyTtsUnavailable() {
        runJavascript("window.__ttsUnavailable && window.__ttsUnavailable()");
    }

    private void sendEvent(String id, String type) {
        runJavascript("window.__ttsEvent && window.__ttsEvent("
                + JSONObject.quote(id) + "," + JSONObject.quote(type) + ")");
    }

    private class TtsBridge {
        @JavascriptInterface
        public String voices() {
            JSONArray result = new JSONArray();
            if (!ready || tts == null) return result.toString();
            Set<Voice> available = tts.getVoices();
            if (available == null) return result.toString();
            for (Voice voice : available) {
                try {
                    result.put(new JSONObject()
                            .put("name", voice.getName())
                            .put("lang", voice.getLocale().toLanguageTag()));
                } catch (JSONException e) {
                    throw new IllegalStateException("Unable to serialize TTS voice", e);
                }
            }
            return result.toString();
        }

        @JavascriptInterface
        public void speak(String id, String text, String voiceName, String language,
                          float rate, float pitch) {
            if (!ready || tts == null) {
                sendEvent(id, "error");
                return;
            }
            Locale locale = Locale.forLanguageTag(language);
            int languageStatus = tts.setLanguage(locale);
            if (languageStatus == TextToSpeech.LANG_MISSING_DATA
                    || languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                sendEvent(id, "error");
                return;
            }

            if (voiceName != null && !voiceName.isEmpty()) {
                Set<Voice> available = tts.getVoices();
                if (available != null) {
                    for (Voice voice : available) {
                        if (voiceName.equals(voice.getName())) {
                            tts.setVoice(voice);
                            break;
                        }
                    }
                }
            }
            tts.setSpeechRate(rate);
            tts.setPitch(pitch);
            if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) {
                sendEvent(id, "error");
            }
        }

        @JavascriptInterface
        public void stop() {
            if (ready && tts != null) tts.stop();
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        ready = false;
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
