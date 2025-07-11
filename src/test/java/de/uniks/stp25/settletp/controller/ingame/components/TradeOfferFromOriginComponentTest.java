package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.*;

import javafx.embed.swing.JFXPanel;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TradeOfferFromOriginComponentTest {

    @BeforeAll
    static void initJfx() {
        new JFXPanel();
    }

    @Test
    @DisplayName("getAutoDeclineDelay returns the expected constant duration")
    void constantAutoDeclineDelay() {
        Duration d = TradeOfferFromOriginComponent.getAutoDeclineDelay();
        assertEquals(Duration.seconds(1000), d);
    }
}

