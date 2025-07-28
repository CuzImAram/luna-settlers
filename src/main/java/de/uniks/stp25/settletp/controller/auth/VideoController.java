package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import javafx.fxml.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.media.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;

@Title("Luna Settlers - Intro Video")
@Controller
public class VideoController extends SimpleController {

    public static final AppLogger log = AppLogger.of(VideoController.class);

    @FXML
    private StackPane videoPane;
    @FXML
    private MediaView mediaView;

    MediaPlayer mediaPlayer; // Changed from private to package-private for testing

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public VideoController() {
    }

    @OnRender
    public void render() {
        try {
            // Load the video file
            String videoPath = Objects.requireNonNull(getClass().getResource(
                "/de/uniks/stp25/settletp/assets/videos/LunaSettlersIntro.mp4")).toExternalForm();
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

    void handleVideoEnd() { // Changed from private to package-private for testing
        // Check if user is logged in from refresh token
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            // User is already logged in, go to main menu
            app.show("/login/mainMenu");
            log.info("Video", "User already logged in, redirecting to main menu");
        } else {
            // No user logged in, go to log in screen
            app.show("/login/login");
            log.info("Video", "No user logged in, redirecting to login screen");
        }
    }

    void handleSkipVideo(MouseEvent event) { // Changed from private to package-private for testing
        skipVideo();
    }

    void handleKeyPressed(KeyEvent event) { // Changed from private to package-private for testing
        // Skip video on any key press (especially Escape or Space)
        if (event.getCode() == KeyCode.ESCAPE || event.getCode() == KeyCode.SPACE
            || event.getCode() == KeyCode.ENTER) {
            skipVideo();
        }
    }

    void skipVideo() { // Changed from private to package-private for testing
        if (mediaPlayer != null) {
            mediaPlayer.stop();
        }
        handleVideoEnd();
    }
}
