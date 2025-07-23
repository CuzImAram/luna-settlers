package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.fxml.FXML;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Title("Luna Settlers - Intro Video")
@Controller
public class VideoController extends SimpleController {

    public static final AppLogger log = AppLogger.of(VideoController.class);

    @FXML
    private StackPane videoPane;
    @FXML
    private MediaView mediaView;

    private MediaPlayer mediaPlayer;

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public VideoController() {
    }

    @OnInit
    public void init() {
        super.init();
    }

    @OnRender
    public void render() {
        // Skip video playback in test environment
        if (System.getProperty("testfx.headless", "false").equals("true")) {
            log.info("Video", "Test environment detected, skipping video playback");
            handleVideoEnd();
            return;
        }

        try {
            // Load the video file
            String videoPath = getClass().getResource(
                "/de/uniks/stp25/settletp/assets/videos/LunaSettlersIntro.mp4").toExternalForm();
            Media media = new Media(videoPath);
            mediaPlayer = new MediaPlayer(media);

            // Configure MediaView
            mediaView.setMediaPlayer(mediaPlayer);
            mediaView.setPreserveRatio(true);
            mediaView.fitWidthProperty().bind(videoPane.widthProperty());
            mediaView.fitHeightProperty().bind(videoPane.heightProperty());

            // Set up event handlers
            mediaPlayer.setOnEndOfMedia(this::handleVideoEnd);
            mediaPlayer.setOnError(() -> {
                log.error("Video", "Error playing video: {}", mediaPlayer.getError());
                handleVideoEnd();
            });

            // Handle click/key events to skip video
            videoPane.setOnMouseClicked(this::handleSkipVideo);
            videoPane.setOnKeyPressed(this::handleKeyPressed);
            videoPane.setFocusTraversable(true);
            videoPane.requestFocus();

            // Start playing
            mediaPlayer.play();

        } catch (Exception e) {
            log.error("Video", "Failed to load video", e);
            handleVideoEnd();
        }
    }

    @OnDestroy
    public void destroy() {
        if (mediaPlayer != null) {
            mediaPlayer.dispose();
        }

        super.dispose();
    }

    private void handleVideoEnd() {
        // Check if user is logged in from refresh token
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            // User is already logged in, go to main menu
            app.show("/login/mainMenu");
            log.info("Video", "User already logged in, redirecting to main menu");
        } else {
            // No user logged in, go to login screen
            app.show("/login/login");
            log.info("Video", "No user logged in, redirecting to login screen");
        }
    }

    private void handleSkipVideo(MouseEvent event) {
        skipVideo();
    }

    private void handleKeyPressed(KeyEvent event) {
        // Skip video on any key press (especially Escape or Space)
        if (event.getCode() == KeyCode.ESCAPE || event.getCode() == KeyCode.SPACE || event.getCode() == KeyCode.ENTER) {
            skipVideo();
        }
    }

    private void skipVideo() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
        }
        handleVideoEnd();
    }
}
