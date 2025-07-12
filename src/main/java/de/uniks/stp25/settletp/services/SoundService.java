package de.uniks.stp25.settletp.services;


import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.util.AppLogger;
import java.awt.GraphicsEnvironment;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SoundService {

    public static final AppLogger log = AppLogger.of(SoundService.class);

    private static final String soundsPath = "/de/uniks/stp25/settletp/assets/sounds/";
    private static boolean muted;

    private MediaPlayer soundPlayer;

    @Inject
    public SoundService() {
    }

    public void playSoundEffect(SoundEnum effect) {
        if (muted || GraphicsEnvironment.isHeadless()) {
            log.debug("SoundService", "Muted.");
            return;
        }

        log.debug("SoundService", "Sound played.");

        // stop playing sounds
        if (soundPlayer != null) {
            soundPlayer.stop();
            soundPlayer.dispose();
        }

        // play new sound
        Media sound = new Media(
            getClass().getResource(soundsPath + effect.getFileName()).toExternalForm());
        soundPlayer = new MediaPlayer(sound);
        soundPlayer.setOnEndOfMedia(soundPlayer::dispose);
        double soundVolume = 0.2;
        soundPlayer.setVolume(soundVolume);
        soundPlayer.play();
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        SoundService.muted = muted;
    }
}
