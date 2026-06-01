package org.banana_republic.audio;

import javafx.application.Platform;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

/**
 * Singleton audio engine untuk BGM dan SFX.
 *
 * BGM: MediaPlayer dengan loop tak terbatas, satu track aktif sekaligus.
 * SFX: AudioClip — pendek, bisa overlap, non-blocking.
 *
 * Semua operasi BGM dijalankan di JavaFX Application Thread via Platform.runLater.
 * AudioClip.play() thread-safe dan tidak memblokir UI thread.
 */
public class AudioEngine {

    private static volatile AudioEngine instance;

    private final Map<SfxEvent, AudioClip> sfxCache = new EnumMap<>(SfxEvent.class);

    private MediaPlayer bgmPlayer;
    private BgmTrack currentTrack;

    private double bgmVolume = 0.6;
    private double sfxVolume = 0.8;
    private boolean muted = false;

    private AudioEngine() {
        preloadSfxAsync();
    }

    public static AudioEngine getInstance() {
        if (instance == null) {
            synchronized (AudioEngine.class) {
                if (instance == null) {
                    instance = new AudioEngine();
                }
            }
        }
        return instance;
    }

    // ── BGM ──────────────────────────────────────────────────────────────────

    public void playBGM(BgmTrack track) {
        if (track == currentTrack && bgmPlayer != null) return;
        Platform.runLater(() -> {
            disposeCurrentBgm();
            currentTrack = track;
            URL url = getClass().getClassLoader().getResource(track.getResourcePath());
            if (url == null) {
                System.err.println("[AudioEngine] BGM not found: " + track.getResourcePath());
                return;
            }
            try {
                String uriStr = url.toURI().toString();
                Media media = new Media(uriStr);
                bgmPlayer = new MediaPlayer(media);
                bgmPlayer.setCycleCount(MediaPlayer.INDEFINITE);
                bgmPlayer.setVolume(muted ? 0.0 : bgmVolume);
                bgmPlayer.setOnError(() ->
                    System.err.println("[AudioEngine] BGM error: " + bgmPlayer.getError())
                );
                bgmPlayer.play();
            } catch (Exception e) {
                System.err.println("[AudioEngine] BGM failed: " + e.getMessage());
            }
        });
    }

    public void stopBGM() {
        Platform.runLater(this::disposeCurrentBgm);
    }

    public void setBgmVolume(double volume) {
        bgmVolume = clamp(volume);
        if (bgmPlayer != null && !muted) {
            Platform.runLater(() -> bgmPlayer.setVolume(bgmVolume));
        }
    }

    // ── SFX ──────────────────────────────────────────────────────────────────

    public void playSfx(SfxEvent event) {
        if (muted) return;
        AudioClip clip = sfxCache.get(event);
        if (clip == null) return;
        clip.setVolume(sfxVolume);
        clip.play(); // AudioClip.play() is non-blocking and can overlap
    }

    public void setSfxVolume(double volume) {
        sfxVolume = clamp(volume);
    }

    // ── Settings ─────────────────────────────────────────────────────────────

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (bgmPlayer != null) {
            Platform.runLater(() -> bgmPlayer.setVolume(muted ? 0.0 : bgmVolume));
        }
    }

    public boolean isMuted()         { return muted; }
    public double getBgmVolume()     { return bgmVolume; }
    public double getSfxVolume()     { return sfxVolume; }
    public BgmTrack getCurrentTrack(){ return currentTrack; }

    public void stopAllSfx() {
        sfxCache.values().forEach(AudioClip::stop);
    }

    public void shutdown() {
        stopAllSfx();
        Platform.runLater(this::disposeCurrentBgm);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void preloadSfxAsync() {
        Thread loader = new Thread(() -> {
            for (SfxEvent event : SfxEvent.values()) {
                URL url = getClass().getClassLoader().getResource(event.getResourcePath());
                if (url == null) continue;
                try {
                    AudioClip clip = new AudioClip(url.toExternalForm());
                    sfxCache.put(event, clip);
                } catch (Exception e) {
                    System.err.println("[AudioEngine] SFX skipped: " + event + " – " + e.getMessage());
                }
            }
        }, "audio-preload");
        loader.setDaemon(true);
        loader.start();
    }

    private void disposeCurrentBgm() {
        if (bgmPlayer != null) {
            bgmPlayer.stop();
            bgmPlayer.dispose();
            bgmPlayer = null;
        }
        currentTrack = null;
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
