package com.homeworkout.clone.core.coach;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/**
 * Manages TextToSpeech coaching voice cues and countdown tones with proper audio-focus ducking.
 */
public final class CoachAudioManager implements TextToSpeech.OnInitListener {

    private final AudioManager audioManager;
    private TextToSpeech tts;
    private ToneGenerator toneGenerator;
    private boolean ttsReady = false;
    private boolean voiceEnabled = true;
    private boolean sfxEnabled = true;
    private float speechRate = 1.0f;

    public CoachAudioManager(Context context) {
        Context appCtx = context.getApplicationContext();
        this.audioManager = (AudioManager) appCtx.getSystemService(Context.AUDIO_SERVICE);
        this.tts = new TextToSpeech(appCtx, this);
        try {
            this.toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 65);
        } catch (RuntimeException ignored) {
            this.toneGenerator = null;
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int langRes = tts.setLanguage(Locale.US);
            ttsReady = langRes != TextToSpeech.LANG_MISSING_DATA && langRes != TextToSpeech.LANG_NOT_SUPPORTED;
            tts.setSpeechRate(speechRate);
        }
    }

    public void configure(boolean voiceEnabled, boolean sfxEnabled, float speechRate) {
        this.voiceEnabled = voiceEnabled;
        this.sfxEnabled = sfxEnabled;
        this.speechRate = Math.max(0.5f, Math.min(2.0f, speechRate));
        if (tts != null && ttsReady) {
            tts.setSpeechRate(this.speechRate);
        }
    }

    public void speak(String text) {
        if (!voiceEnabled || !ttsReady || tts == null || text == null || text.isEmpty()) return;
        requestTransientFocus();
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coach-" + System.nanoTime());
    }

    public void playTickBeep(boolean finalWhistle) {
        if (!sfxEnabled || toneGenerator == null) return;
        requestTransientFocus();
        toneGenerator.startTone(
                finalWhistle ? ToneGenerator.TONE_PROP_BEEP2 : ToneGenerator.TONE_PROP_BEEP,
                finalWhistle ? 240 : 120
        );
    }

    private void requestTransientFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest req = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                    .build();
            audioManager.requestAudioFocus(req);
        }
    }

    public void release() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
            ttsReady = false;
        }
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}
