package de.uniks.stp25.settletp.util;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;

public class SoundUtil {
    static {
        new javafx.embed.swing.JFXPanel(); // initialize JavaFX toolkit
    }

    private static MediaPlayer mediaPlayer;

    public static void playMp3(String resourcePath) {
        try {
            URL soundUrl = SoundUtil.class.getResource(resourcePath);
            if (soundUrl == null) {
                System.err.println("Sound not found: " + resourcePath);
                return;
            }

            Media media = new Media(soundUrl.toExternalForm());
            if (mediaPlayer != null) {
                mediaPlayer.dispose(); // clean up previous player
            }

            mediaPlayer = new MediaPlayer(media);
            mediaPlayer.setVolume(1.0);
            mediaPlayer.setMute(false);

            mediaPlayer.setOnReady(() -> {
                System.out.println("Media is ready");
                mediaPlayer.play();
            });

            mediaPlayer.setOnPlaying(() -> System.out.println("Media is playing"));
            mediaPlayer.setOnEndOfMedia(() -> System.out.println("Media finished"));
            mediaPlayer.setOnError(() -> System.err.println("Media error: " + mediaPlayer.getError()));

            mediaPlayer.statusProperty().addListener((obs, oldStatus, newStatus) ->
                    System.out.println("MediaPlayer status changed: " + newStatus));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}