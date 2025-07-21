package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.rest.UserService;
import io.reactivex.rxjava3.core.Observable;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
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
    public void  testPlayButton() {

        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.mainLobbyButton);
        assertEquals("Luna Settlers", stage.getTitle());
    }

    @Test
    public void testLogoutButton() {
        assertEquals("Luna Settlers - Main Menu", stage.getTitle());
        clickOn(mainMenuController.logoutButton);
        assertEquals("Luna Settlers", stage.getTitle());
    }

}
