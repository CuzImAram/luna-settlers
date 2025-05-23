package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.App;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.testfx.framework.junit5.ApplicationTest;
import static org.junit.jupiter.api.Assertions.*;

@MockitoSettings(strictness = Strictness.LENIENT)
public class GameLobbyUITest extends ApplicationTest {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/de/uniks/stp25/settletp/controller/menu/GameLobby.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @Test
    public void gameLobbyTest(){
        assertNotNull(lookup("#gameNameLabel").queryAs(Label.class));
        assertNotNull(lookup("#readyErrorLabel").queryAs(Label.class));
        assertNotNull(lookup("#toggleSoundButton").queryAs(Button.class));
        assertNotNull(lookup("#leaveButton").queryAs(Button.class));
        assertNotNull(lookup("#startGameButton").queryAs(Button.class));
    }
}
