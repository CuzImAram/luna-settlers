package de.uniks.stp25.settletp.controller.auth.components;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.AvatarUtil;
import java.lang.reflect.Method;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

class AvatarPickerComponentTest extends ApplicationTest {

    private AvatarPickerComponent picker;
    private StackPane root;

    // helper: call private fillPreviewButton(Image) via reflection
    private static void invokeFillPreview(AvatarPickerComponent cmp, Image img) {
        try {
            Method m = AvatarPickerComponent.class
                .getDeclaredMethod("fillPreviewButton", Image.class);
            m.setAccessible(true);
            m.invoke(cmp, img);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // helper: call private createAvatarButton(String, Image) via reflection
    private static Button invokeCreateAvatarButton(AvatarPickerComponent cmp,
        String path,
        Image img) {
        try {
            Method m = AvatarPickerComponent.class
                .getDeclaredMethod("createAvatarButton", String.class, Image.class);
            m.setAccessible(true);
            return (Button) m.invoke(cmp, path, img);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // helper: invoke private openOverlay()
    private static void invokeOpenOverlay(AvatarPickerComponent cmp) {
        try {
            Method m = AvatarPickerComponent.class.getDeclaredMethod("openOverlay");
            m.setAccessible(true);
            m.invoke(cmp);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Start
    public void start(Stage stage) {
        root = new StackPane();
        picker = new AvatarPickerComponent();

        // inject missing FXML / DI fields
        picker.blocker = new Region();                  // overlay blocker
        picker.isBurgerMenuComponent = Boolean.FALSE;   // normal mode, not burger
        TokenProvider mockProvider = mock(TokenProvider.class);
        when(mockProvider.getCurrentUser()).thenReturn(null); // no user needed
        picker.tokenProvider = mockProvider;

        stage.setScene(new Scene(root, 300, 200));
        stage.show();
    }

    // openOverlay should make component visible and managed
    @Test
    void openOverlay_setsVisibleAndManaged() {
        Platform.runLater(() -> {
            Button trigger = new Button("trigger");
            root.getChildren().add(trigger);

            picker.previewButton = trigger;
            picker.pane = root;

            picker.prepare();            // installs handler and adds itself
            trigger.fire();              // opens overlay
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(picker.isVisible());
        assertTrue(picker.isManaged());
    }

    // if previewButton is null no exception is thrown
    @Test
    void fillPreviewButton_withNullButton_doesNothing() {
        Platform.runLater(() -> picker.previewButton = null);
        WaitForAsyncUtils.waitForFxEvents();

        assertDoesNotThrow(() -> {
            Platform.runLater(() ->
                invokeFillPreview(picker, AvatarPickerComponent.DEFAULT_AVATAR));
            WaitForAsyncUtils.waitForFxEvents();
        });
    }

    // for non default image setGraphic(..) must be called once
    @Test
    void fillPreviewButton_setsGraphic_forNonDefaultImage() {
        Button mockBtn = Mockito.mock(Button.class);
        Platform.runLater(() -> picker.previewButton = mockBtn);
        WaitForAsyncUtils.waitForFxEvents();

        Image other = new javafx.scene.image.WritableImage(30, 30); // simple dummy image

        Platform.runLater(() -> invokeFillPreview(picker, other));
        WaitForAsyncUtils.waitForFxEvents();

        verify(mockBtn, times(1)).setGraphic(any(ImageView.class));
    }

    // test the lambda inside createAvatarButton(..)
    @Test
    void createAvatarButton_action_updatesStateAndClosesOverlay() {
        String path = "/dummy/avatar.png";
        Image img = new javafx.scene.image.WritableImage(60, 60);

        // static mock returns the same value for any path
        try (var utilMock = Mockito.mockStatic(AvatarUtil.class)) {
            utilMock.when(() -> AvatarUtil.getBase64AvatarFromResource(anyString()))
                .thenReturn("BASE64DATA");

            AvatarPickerComponent spyPicker = Mockito.spy(picker);

            Platform.runLater(() -> {
                // mandatory fields for the spy
                spyPicker.blocker = new Region();
                spyPicker.isBurgerMenuComponent = Boolean.FALSE;
                spyPicker.onSelect = new javafx.beans.property.SimpleStringProperty();
                spyPicker.previewButton = new Button();

                // make overlay visible
                invokeOpenOverlay(spyPicker);

                // create button and fire its action
                Button avatarBtn = invokeCreateAvatarButton(spyPicker, path, img);
                root.getChildren().add(avatarBtn);
                avatarBtn.fire();
            });
            WaitForAsyncUtils.waitForFxEvents();

            // verify side-effects
            assertFalse(spyPicker.isVisible());
            assertFalse(spyPicker.isManaged());
        }
    }
}