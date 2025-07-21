package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.testfx.util.WaitForAsyncUtils.*;

import de.uniks.stp25.settletp.controller.ingame.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import java.util.*;
import javafx.application.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import org.junit.jupiter.api.*;


public class TradeStatusComponentTest extends InGameControllerTest {

    private TradeStatusComponent component;
    private ActiveGameCache activeGameCache;
    private Player player;
    private User user;

    @BeforeEach
    public void setUp() {
        activeGameCache = mock(ActiveGameCache.class);
        component = new TradeStatusComponent();
        component.activeGameCache = activeGameCache;

        // manually instantiate FXML nodes
        component.playerImage = new ImageView();
        component.playerNameLabel = new Label();
        component.counterOffer = new ImageView();
        component.playerBox = new HBox();

        // params
        player = new Player(
            "game1",
            "u1",
            "red",
            false,
            0,
            Collections.emptyMap(),
            Collections.emptyMap(),
            0,
            0,false, false,
            Collections.emptyMap()
            , null, 0
        );

        component.player = player;
        user = new User("u1", "Alice", "avatar.png", "", "", null);
        component.user = user;

        // stub cache

    }

    /**
     * Renders user info: sets name label text and avatar image based on provided User.
     */
    @Test
    public void testRenderUserInfo_setsNameAndImage() {
        Platform.runLater(component::renderUserInfo);
        waitForFxEvents();

        assertEquals("Alice", component.playerNameLabel.getText());
        assertNotNull(component.playerImage.getImage());
    }

    /**
     * When status is 0, the player box should be disabled, name text white, and no counter offer
     * visible.
     */
    @Test
    public void testUpdateStatusStyle_case0() throws Exception {
        // status 0 → disabled, white text, no counterOffer
        // call private method via reflection
        var m = TradeStatusComponent.class.getDeclaredMethod("updateStatusStyle");
        m.setAccessible(true);

        Platform.runLater(() -> {
            try {
                m.invoke(component);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        assertTrue(component.playerBox.isDisable());
        assertTrue(component.playerNameLabel.getStyle().contains("white"));
        assertFalse(component.counterOffer.isVisible());
    }

    /**
     * When status is 3, the player box should be enabled, name text white, and counter offer
     * visible.
     */
    @Test
    public void testUpdateStatusStyle_case3() throws Exception {
        // status 3 → enabled, white text, counterOffer visible
        component.player = new Player(player.gameId(), player.userId(), player.color(),
            player.active(),
            player.foundingRoll(), player.resources(), player.remainingBuildings(),
            player.victoryPoints(), player.longestRoad(), player.hasLongestRoad(),
            player.hasLargestArmy(), player.previousTradeOffer(), null, 3);
        var m = TradeStatusComponent.class.getDeclaredMethod("updateStatusStyle");
        m.setAccessible(true);

        Platform.runLater(() -> {
            try {
                m.invoke(component);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        assertFalse(component.playerBox.isDisable());
        assertTrue(component.playerNameLabel.getStyle().contains("white"));
        assertTrue(component.counterOffer.isVisible());
    }
}