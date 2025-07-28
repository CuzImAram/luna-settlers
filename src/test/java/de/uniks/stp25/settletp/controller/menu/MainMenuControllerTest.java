package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.controller.menu.components.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.*;
import org.mockito.junit.jupiter.*;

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
        assertInstanceOf(SettingsComponent.class,
            mainMenuController.overlayPane.getChildren().getFirst());
    }

    @Test
    public void testMapEditorButton() {
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.mapEditorButton);
        assertEquals("Luna Settlers - Edit Menu", stage.getTitle());
    }
}
