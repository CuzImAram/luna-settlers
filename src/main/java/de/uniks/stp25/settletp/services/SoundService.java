package de.uniks.stp25.settletp.services;


import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.util.AppLogger;
import java.awt.GraphicsEnvironment;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SoundService {

    public static final AppLogger log = AppLogger.of(SoundService.class);

    private static final String soundsPath = "/de/uniks/stp25/settletp/assets/sounds/";

    private static boolean mutedVFX;
    private static boolean mutedMusic;

    private MediaPlayer vfxPlayer;
    private MediaPlayer musicPlayer;

    private double vfxVolume = .6;
    private double musicVolume = .6;

    @Inject
    public SoundService() {
    }

    public void playSoundEffect(SoundEnum effect) {
        if (mutedVFX || GraphicsEnvironment.isHeadless()) {
            log.debug("SS", "Muted VXF.");
            return;
        }

        log.debug("SS", "VFX played.");

        // stop playing sounds
        if (vfxPlayer != null) {
            vfxPlayer.stop();
            vfxPlayer.dispose();
            vfxPlayer = null;
        }

        // play new sound
        Media sound = new Media(
            Objects.requireNonNull(getClass().getResource(soundsPath + effect.getFileName()))
                .toExternalForm());
        vfxPlayer = new MediaPlayer(sound);
        vfxPlayer.setOnEndOfMedia(() -> {
            vfxPlayer.stop();
            vfxPlayer.dispose();
            vfxPlayer = null;
        });
        double soundVolume = this.vfxVolume;
        vfxPlayer.setVolume(soundVolume);
        vfxPlayer.play();
    }

    public void playMusic() {
        if (mutedMusic || GraphicsEnvironment.isHeadless()) {
            return;
        }

        List<String> tracks = new ArrayList<>();
        try {
            Path musicDir = Paths.get(
                Objects.requireNonNull(
                        getClass().getResource(
                            "/de/uniks/stp25/settletp/assets/music"))
                    .toURI());

            try (DirectoryStream<Path> ds =
                Files.newDirectoryStream(musicDir,
                    "*.{mp3,wav,ogg,aiff}")) {
                for (Path p : ds) {
                    tracks.add(p.toUri().toString());
                }
            }
        } catch (Exception ex) {
            log.error("SS", "Error while loading music {}", ex);
            return; // no audio files found
        }
        if (tracks.isEmpty()) {
            return;
        }

        Runnable playNext = new Runnable() {
            final Random rnd = new Random();

            @Override
            public void run() {
                String next = tracks.get(rnd.nextInt(tracks.size()));

                if (musicPlayer != null) {
                    musicPlayer.stop();
                    musicPlayer.dispose();
                    musicPlayer = null;
                }
                musicPlayer = new MediaPlayer(new Media(next));
                musicPlayer.setVolume(musicVolume);
                musicPlayer.setOnEndOfMedia(this);
                musicPlayer.play();
            }
        };

        playNext.run();
    }

    public void stopMusic() {
        // stop playing music
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
        }
    }

    public boolean isVFXMuted() {
        return mutedVFX;
    }

    public void setVFXMuted(boolean muted) {
        SoundService.mutedVFX = muted;
    }

    public boolean isMusicMuted() {
        return mutedMusic;
    }

    public void setMusicMuted(boolean muted) {
        SoundService.mutedMusic = muted;
        if (muted) {
            stopMusic();
        } else {
            playMusic();
        }
    }

    public void setVFXVolume(double volume) {
        this.vfxVolume = volume;
        if (vfxPlayer != null && volume > 0 && volume < 1) {
            vfxPlayer.setVolume(volume);
        }
    }

    public double getVFXVolume() {
        return vfxVolume;
    }

    public void setMusicVolume(double volume) {
        this.musicVolume = volume;
        if (musicPlayer != null && volume > 0 && volume < 1) {
            musicPlayer.setVolume(this.musicVolume);
        }
    }

    public double getMusicVolume() {
        return musicVolume;
    }

}
