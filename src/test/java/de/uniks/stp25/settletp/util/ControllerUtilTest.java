package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import javafx.embed.swing.JFXPanel;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControllerUtilTest {

    @BeforeAll
    static void initJfx() {
        new JFXPanel();
    }

    @Test
    @DisplayName("updateResourceCountLabel sets text and color correctly")
    void updateResourceCountLabelColors() {
        Label lbl = new Label();

        ControllerUtil.updateResourceCountLabel(lbl, 5);
        assertEquals("5", lbl.getText());
        assertTrue(lbl.getStyle().contains("rgba(0, 255, 30")); // green

        ControllerUtil.updateResourceCountLabel(lbl, -3);
        assertEquals("3", lbl.getText());
        assertTrue(lbl.getStyle().contains("rgba(202, 16, 16")); // red

        ControllerUtil.updateResourceCountLabel(lbl, 0);
        assertEquals("0", lbl.getText());
        assertTrue(lbl.getStyle().contains("white"));
    }

    @Test
    @DisplayName("dimmer applies rgba background style")
    void dimmerSetsBackground() {
        StackPane pane = new StackPane();
        ControllerUtil.dimmer(pane);
        assertTrue(pane.getStyle().contains("rgba(0, 0, 0, 0.6)"));
    }
}

