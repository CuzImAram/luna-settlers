package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Member;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import org.junit.jupiter.api.BeforeEach;

/**
 * Unit tests for the pure UI logic in GameLobbyPlayerListItemComponent.
 */
class GameLobbyPlayerListItemComponentUnitTest {

    @BeforeEach
    void setUp() throws Exception {
        GameLobbyPlayerListItemComponent comp = new GameLobbyPlayerListItemComponent();
        // Create dummy member
        comp.member = new Member("c", "u", "g1", "user1", false, null, false);

        // Prepare UI controls
        ImageView avatarImage = new ImageView();
        Label playerName = new Label();
        ImageView hostIcon = new ImageView();
        Button kickButton = new Button();
        Button readyButton = new Button();

        // Inject private FXML fields via reflection
        for (String name : new String[]{"avatarImage", "playerNameLabel", "hostIcon", "kickButton",
            "readyButton"}) {
            var field = GameLobbyPlayerListItemComponent.class.getDeclaredField(name);
            field.setAccessible(true);
            switch (name) {
                case "avatarImage" -> field.set(comp, avatarImage);
                case "playerNameLabel" -> field.set(comp, playerName);
                case "hostIcon" -> field.set(comp, hostIcon);
                case "kickButton" -> field.set(comp, kickButton);
                case "readyButton" -> field.set(comp, readyButton);
            }
        }
    }
}