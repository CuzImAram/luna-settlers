package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.menu.components.SettingsComponent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class MainMenuControllerTest extends ControllerTest {

    protected MainMenuController mainMenuController;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        mainMenuController = testComponent.mainMenuController().get();

        app.show(mainMenuController);
    }

    @Test
    public void testPlayButton() {
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.mainLobbyButton);
        assertEquals("Luna Settlers - Main Lobby", stage.getTitle());
    }

    @Test
    public void testLogoutButton() {
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.logoutButton);
        assertEquals("Luna Settlers - Login", stage.getTitle());
    }

    @Test
    public void testSettingsButton() {
        assertEquals(1, mainMenuController.overlayPane.getChildren().size());
        assertInstanceOf(VBox.class, mainMenuController.overlayPane.getChildren().getFirst());
        assertNull(mainMenuController.settingsComponent);
        clickOn(mainMenuController.bigSettingsButton);
        assertNotNull(mainMenuController.settingsComponent);
        assertEquals(1, mainMenuController.overlayPane.getChildren().size());
        assertInstanceOf(SettingsComponent.class, mainMenuController.overlayPane.getChildren().getFirst());
    }

    @Test
    public void testMapEditorButton() {
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.mapEditorButton);
        assertEquals("Luna Settlers - Edit Menu", stage.getTitle());
    }
}
