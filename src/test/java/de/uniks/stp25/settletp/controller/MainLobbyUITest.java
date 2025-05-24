package de.uniks.stp25.settletp.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

public class MainLobbyUITest extends ApplicationTest {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/de/uniks/stp25/settletp/controller/menu/MainLobby.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    @Test
    public void mainLobbyTest() {
        assertNotNull(lookup("#createGameButton").queryAs(Button.class));
        assertNotNull(lookup("#logoutButton").queryAs(Button.class));
        assertNotNull(lookup("#toggleSoundButton").queryAs(Button.class));
        assertNotNull(lookup("#welcomeLabel").queryAs(Label.class));
        assertNotNull(lookup("#playersContainer").queryAs(VBox.class));
        assertNotNull(lookup("#gamesContainer").queryAs(VBox.class));
    }
}
