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

    private GameLobbyPlayerListItemComponent comp;
    private ImageView avatarImage;
    private Label playerName;
    private ImageView hostIcon;
    private Button kickButton;
    private Button readyButton;
    private Member member;

    @BeforeEach
    void setUp() throws Exception {
        comp = new GameLobbyPlayerListItemComponent();
        // Create dummy member
        member = new Member("c", "u", "g1", "user1", false, null, false);
        comp.member = member;

        // Prepare UI controls
        avatarImage = new ImageView();
        playerName = new Label();
        hostIcon = new ImageView();
        kickButton = new Button();
        readyButton = new Button();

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