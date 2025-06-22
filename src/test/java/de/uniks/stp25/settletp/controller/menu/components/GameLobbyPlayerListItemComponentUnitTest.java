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

    /*
    @Test
    void updateHostViews_nonHostAndHost() {
        // Case: member is not host
        comp.updateHostViews("owner1");
        assertFalse(hostIcon.isVisible());
        assertTrue(kickButton.isVisible());

        // Case: member is host
        comp.updateHostViews("user1");
        assertTrue(hostIcon.isVisible());
        assertFalse(kickButton.isVisible());
    }

    @Test
    void updateReadyStyleAndLabel() {
        // not ready
        comp.updateReadyStyle(false);
        comp.updateReadyButtonLabel(false);
        assertTrue(playerName.getStyle().contains("red"));
        assertEquals("Ready", readyButton.getText());

        // ready
        comp.updateReadyStyle(true);
        comp.updateReadyButtonLabel(true);
        assertTrue(playerName.getStyle().contains("green"));
        assertEquals("Unready", readyButton.getText());
    }

    @Test
    void updateAvatarAndName_setsNameAndAvatar() {
        comp.updateAvatarAndName("Alice","");
        assertEquals("Alice", playerName.getText());
        assertNotNull(avatarImage.getImage());
    }

     */
}