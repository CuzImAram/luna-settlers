package de.uniks.stp25.settletp.controller.auth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.User;
import javafx.application.Platform;
import javafx.scene.input.KeyCode;
import javafx.scene.media.MediaPlayer;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class VideoControllerTest extends ControllerTest {

    private VideoController videoController;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        videoController = testComponent.videoController().get();
        app.show(videoController);
    }

    @Test
    public void testInitialization() {
        // Test that init method calls super.init() without errors
        assertDoesNotThrow(() -> videoController.init());
    }

    @Test
    public void testVideoEndWithLoggedInUser() {
        // Arrange
        User mockUser = new User("testId", "testUser", "online", "2023-01-01", "2023-01-01", null);
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(mockUser);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleVideoEnd());
        waitForFxEvents();

        // Assert - Check that we navigated to main menu
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
    }

    @Test
    public void testVideoEndWithoutLoggedInUser() {
        // Arrange
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleVideoEnd());
        waitForFxEvents();

        // Assert - Check that we navigated to lo gin
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testVideoEndWithNullTokenProvider() {
        // Arrange - Create a new controller instance with null tokenProvider
        VideoController testController = new VideoController();
        testController.app = app;
        testController.tokenProvider = null;

        // Act - Run on JavaFX thread
        Platform.runLater(testController::handleVideoEnd);
        waitForFxEvents();

        // Assert - Should navigate to lo gin when tokenProvider is null
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testSkipVideoStopsMediaPlayer() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.skipVideo());
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testSkipVideoWithNullMediaPlayer() {
        // Arrange
        videoController.mediaPlayer = null;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act & Assert - Run on JavaFX thread
        Platform.runLater(() -> assertDoesNotThrow(() -> videoController.skipVideo()));
        waitForFxEvents();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testHandleKeyPressedEscape() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleKeyPressed(createKeyEvent(KeyCode.ESCAPE)));
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testHandleKeyPressedSpace() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleKeyPressed(createKeyEvent(KeyCode.SPACE)));
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testHandleKeyPressedEnter() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleKeyPressed(createKeyEvent(KeyCode.ENTER)));
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testHandleKeyPressedOtherKey() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleKeyPressed(createKeyEvent(KeyCode.A)));
        waitForFxEvents();

        // Assert - Should not stop media player for other keys
        verify(mockMediaPlayer, never()).stop();
        // Title should remain unchanged
        assertEquals("Luna Settlers - Intro Video", stage.getTitle());
    }

    @Test
    public void testHandleSkipVideoMouseEvent() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleSkipVideo(null));
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testDestroyWithMediaPlayer() {
        // Arrange
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;

        // Act
        videoController.destroy();

        // Assert
        verify(mockMediaPlayer).dispose();
    }

    @Test
    public void testDestroyWithNullMediaPlayer() {
        // Arrange
        videoController.mediaPlayer = null;

        // Act & Assert
        assertDoesNotThrow(() -> videoController.destroy());
    }

    @Test
    public void testTitleAnnotation() {
        // Test that the controller has the correct title annotation
        assertTrue(VideoController.class.isAnnotationPresent(
            org.fulib.fx.annotation.controller.Title.class));

        org.fulib.fx.annotation.controller.Title titleAnnotation =
            VideoController.class.getAnnotation(org.fulib.fx.annotation.controller.Title.class);

        assertNotNull(titleAnnotation);
        assertEquals("Luna Settlers - Intro Video", titleAnnotation.value());
    }

    @Test
    public void testControllerAnnotation() {
        // Test that the controller has the @Controller annotation
        assertTrue(VideoController.class.isAnnotationPresent(
            org.fulib.fx.annotation.controller.Controller.class));
    }

    @Test
    public void testLoggerInitialization() {
        // Test that the logger is properly initialized
        assertNotNull(VideoController.log);
    }

    @Test
    public void testSkipVideoCallsHandleVideoEnd() {
        // Arrange
        User mockUser = new User("testId", "testUser", "online", "2023-01-01", "2023-01-01", null);
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(mockUser);
        MediaPlayer mockMediaPlayer = mock(MediaPlayer.class);
        videoController.mediaPlayer = mockMediaPlayer;

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.skipVideo());
        waitForFxEvents();

        // Assert
        verify(mockMediaPlayer).stop();
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
    }

    @Test
    public void testHandleKeyPressedWithNullMediaPlayer() {
        // Arrange
        videoController.mediaPlayer = null;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act & Assert - Run on JavaFX thread
        Platform.runLater(() -> assertDoesNotThrow(
            () -> videoController.handleKeyPressed(createKeyEvent(KeyCode.ESCAPE))));
        waitForFxEvents();
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testHandleSkipVideoWithNullMediaPlayer() {
        // Arrange
        videoController.mediaPlayer = null;
        when(testComponent.tokenProvider().getCurrentUser()).thenReturn(null);

        // Act - Run on JavaFX thread
        Platform.runLater(() -> videoController.handleSkipVideo(null));
        waitForFxEvents();

        // Assert - Should still navigate even without media player
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    private javafx.scene.input.KeyEvent createKeyEvent(KeyCode keyCode) {
        return new javafx.scene.input.KeyEvent(
            javafx.scene.input.KeyEvent.KEY_PRESSED,
            "", "", keyCode, false, false, false, false
        );
    }
}
