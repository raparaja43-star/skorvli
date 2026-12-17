(function () {
  const nativeTts = !!window.AndroidTTS;
  const callbacks = new Map();
  let nextId = 0;

  window.__ttsVoices = function () {
    window.dispatchEvent(new Event("skor-voices-changed"));
  };

  window.__ttsUnavailable = function () {
    window.dispatchEvent(new Event("skor-tts-unavailable"));
  };

  window.__ttsEvent = function (id, type) {
    const handlers = callbacks.get(id);
    if (!handlers) return;
    if (type === "start" && handlers.onStart) handlers.onStart();
    if (type === "error" && handlers.onError) handlers.onError();
    if (type === "end" || type === "error") {
      if (handlers.onEnd) handlers.onEnd();
      callbacks.delete(id);
    }
  };

  window.SkorTTS = {
    isNative: nativeTts,
    getVoices: function () {
      if (!nativeTts) return window.speechSynthesis.getVoices();
      try {
        return JSON.parse(window.AndroidTTS.voices());
      } catch (error) {
        console.error("Tidak dapat memuat suara TTS Android.", error);
        return [];
      }
    },
    speak: function (text, voice, language, rate, pitch, handlers) {
      if (!nativeTts) {
        const utterance = new SpeechSynthesisUtterance(text);
        if (voice) utterance.voice = voice;
        utterance.lang = language;
        utterance.rate = rate;
        utterance.pitch = pitch;
        utterance.onstart = handlers.onStart;
        utterance.onend = handlers.onEnd;
        utterance.onerror = handlers.onError;
        window.speechSynthesis.speak(utterance);
        return;
      }

      const id = "skor-tts-" + (++nextId);
      callbacks.set(id, handlers);
      window.AndroidTTS.speak(
        id,
        text,
        voice ? voice.name : "",
        language,
        rate,
        pitch
      );
    },
    cancel: function () {
      if (nativeTts) {
        window.AndroidTTS.stop();
        callbacks.clear();
      } else {
        window.speechSynthesis.cancel();
      }
    }
  };

  if (!nativeTts && window.speechSynthesis) {
    window.speechSynthesis.addEventListener("voiceschanged", window.__ttsVoices);
  }
})();
