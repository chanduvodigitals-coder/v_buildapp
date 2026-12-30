package com.homeworkout.clone.core.coach;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Clean-room procedural upbeat workout beat synthesizer (zero external MP3 copyrights, 100% offline).
 * Produces 3 energetic fitness backing grooves using Android AudioTrack with real-time volume,
 * play/pause, repeat, and track switching.
 */
public final class WorkoutMusicPlayer {

    public static final class Track {
        public final String title;
        public final String artist;
        public final int bpm;
        public final double rootHz;

        public Track(String title, String artist, int bpm, double rootHz) {
            this.title = title;
            this.artist = artist;
            this.bpm = bpm;
            this.rootHz = rootHz;
        }
    }

    public static final Track[] TRACKS = new Track[] {
        new Track("Dancing All Night", "Home Workout Music", 124, 110.0),
        new Track("Energy Boost", "Home Workout Music", 132, 130.81),
        new Track("Power Cardio Beat", "Home Workout Music", 140, 146.83)
    };

    private static final int SAMPLE_RATE = 22050;

    private volatile boolean enabled = true;
    private volatile boolean playing = false;
    private volatile boolean repeat = true;
    private volatile float volume = 0.35f;
    private volatile int trackIndex = 0;
    private volatile boolean released = false;

    private Thread workerThread;
    private AudioTrack audioTrack;

    public WorkoutMusicPlayer(boolean initialEnabled, float initialVolume) {
        this.enabled = initialEnabled;
        this.volume = Math.max(0f, Math.min(1f, initialVolume));
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pause();
        }
    }

    public void setVolume(float vol) {
        this.volume = Math.max(0f, Math.min(1f, vol));
        if (audioTrack != null) {
            try {
                audioTrack.setVolume(this.volume);
            } catch (IllegalStateException ignored) {}
        }
    }

    public void setRepeat(boolean repeat) {
        this.repeat = repeat;
    }

    public void setTrackIndex(int index) {
        int safe = ((index % TRACKS.length) + TRACKS.length) % TRACKS.length;
        this.trackIndex = safe;
    }

    public void nextTrack() {
        setTrackIndex(trackIndex + 1);
    }

    public void prevTrack() {
        setTrackIndex(trackIndex - 1);
    }

    public boolean isPlaying() {
        return playing && enabled && !released;
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public void play() {
        if (released || !enabled) return;
        if (playing) return;
        playing = true;
        workerThread = new Thread(this::renderLoop, "hw-workout-music");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    public void pause() {
        playing = false;
        Thread t = workerThread;
        workerThread = null;
        if (t != null) {
            t.interrupt();
        }
    }

    public void togglePlayPause() {
        if (playing) pause();
        else play();
    }

    public void release() {
        released = true;
        pause();
        if (audioTrack != null) {
            try {
                audioTrack.stop();
                audioTrack.release();
            } catch (IllegalStateException ignored) {}
            audioTrack = null;
        }
    }

    private void renderLoop() {
        int minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );
        int bufSize = Math.max(minBuf, SAMPLE_RATE / 4);

        AudioTrack track;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            track.setVolume(volume);
            track.play();
            audioTrack = track;
        } catch (RuntimeException ex) {
            playing = false;
            return;
        }

        short[] buffer = new short[1024];
        long sampleCounter = 0L;
        int currentTrackBar = 0;

        // Clean chord progression multipliers (minor uplifting workout groove)
        double[] chordScale = new double[] { 1.0, 1.1892, 1.3348, 1.4983 };

        while (playing && enabled && !released && !Thread.currentThread().isInterrupted()) {
            Track tr = TRACKS[trackIndex];
            double samplesPerBeat = SAMPLE_RATE * 60.0 / tr.bpm;
            double samplesPerBar = samplesPerBeat * 4.0;

            for (int i = 0; i < buffer.length; i++) {
                double beatPos = (sampleCounter % samplesPerBeat) / samplesPerBeat;
                int beatInBar = (int) ((sampleCounter / samplesPerBeat) % 4);
                int barIndex = (int) ((sampleCounter / samplesPerBar) % 4);
                double timeSec = sampleCounter / (double) SAMPLE_RATE;

                // Punchy kick drum on every beat
                double kickEnv = Math.exp(-beatPos * 14.0);
                double kickFreq = 52.0 + 110.0 * Math.exp(-beatPos * 26.0);
                double kick = Math.sin(2.0 * Math.PI * kickFreq * (beatPos * (60.0 / tr.bpm))) * kickEnv * 0.42;

                // Off-beat subtle hi-hat groove
                double hatPos = ((sampleCounter + samplesPerBeat * 0.5) % samplesPerBeat) / samplesPerBeat;
                double hatEnv = Math.exp(-hatPos * 42.0);
                double noise = (((sampleCounter * 1103515245L + 12345L) >> 16) & 0x7FFF) / 32767.0 - 0.5;
                double hat = noise * hatEnv * 0.14;

                // Warm synth bass + uplifting arpeggio pulse
                double bassRoot = tr.rootHz * chordScale[barIndex];
                double bassEnv = Math.exp(-beatPos * 4.8);
                double bass = (Math.sin(2.0 * Math.PI * bassRoot * timeSec) * 0.7
                        + Math.sin(4.0 * Math.PI * bassRoot * timeSec) * 0.3) * bassEnv * 0.24;

                double arpMult = (beatInBar == 0) ? 2.0 : (beatInBar == 1) ? 2.378 : (beatInBar == 2) ? 3.0 : 2.67;
                double arp = Math.sin(2.0 * Math.PI * bassRoot * arpMult * timeSec)
                        * Math.exp(-beatPos * 7.5) * 0.11;

                double mix = Math.max(-0.95, Math.min(0.95, (kick + hat + bass + arp) * volume));
                buffer[i] = (short) (mix * Short.MAX_VALUE);

                sampleCounter++;
                if (!repeat && sampleCounter > (long) (samplesPerBar * 32)) {
                    currentTrackBar++;
                    if (currentTrackBar >= 1) {
                        nextTrack();
                        sampleCounter = 0L;
                        currentTrackBar = 0;
                    }
                }
            }

            try {
                track.write(buffer, 0, buffer.length);
            } catch (IllegalStateException ex) {
                break;
            }
        }

        try {
            track.stop();
            track.release();
        } catch (IllegalStateException ignored) {}
        if (audioTrack == track) audioTrack = null;
    }
}
