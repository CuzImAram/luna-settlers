package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import java.net.URL;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javax.inject.Inject;

public class SoundUtil {

    public static boolean muted;

    public static final AppLogger log = AppLogger.of(SoundUtil.class);

    static {
        new javafx.embed.swing.JFXPanel(); // initialize JavaFX toolkit
    }

    private static MediaPlayer mediaPlayer;

    public static void playMp3(String resourcePath) {
        if(!muted) {
            try {
                URL soundUrl = SoundUtil.class.getResource(resourcePath);
                if (soundUrl == null) {
                    log.error("Sound", "Sound resource not found: {}", resourcePath);
                    return;
                }

                Media media = new Media(soundUrl.toExternalForm());
                mediaPlayer = new MediaPlayer(media);
                mediaPlayer.setVolume(1.0);
                mediaPlayer.setMute(false);

                mediaPlayer.setOnReady(() -> mediaPlayer.play());

                // Auto-cleanup
                mediaPlayer.setOnEndOfMedia(() -> mediaPlayer.dispose());
                mediaPlayer.setOnError(() -> {
                    log.error("Sound", "Playback error: {}", mediaPlayer.getError());
                    mediaPlayer.dispose();
                });

                mediaPlayer.statusProperty()
                    .addListener(
                        (obs, oldStatus, newStatus) ->
                            log.debug("Sound", "MediaPlayer status changed: {}", newStatus));

            } catch (Exception e) {
                log.error("Sound", "error while playing sound", e);
            }
        }
    }
}