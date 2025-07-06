package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import java.util.Collections;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.collections.ObservableMap;
import javafx.collections.FXCollections;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.testfx.util.WaitForAsyncUtils.*;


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
            0,
            Collections.emptyMap()
        );

        component.player = player;
        user = new User("u1", "Alice", "avatar.png", "", "", null);
        component.user = user;

        // stub cache
        ObservableMap<Player, Integer> tradeStatusMap =
            FXCollections.observableMap(new HashMap<>());
        when(activeGameCache.getTradeStatus()).thenReturn(tradeStatusMap);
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
        activeGameCache.getTradeStatus().put(player, 0);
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
        activeGameCache.getTradeStatus().put(player, 3);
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