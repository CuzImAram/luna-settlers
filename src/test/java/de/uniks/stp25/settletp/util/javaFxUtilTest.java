package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;


class JavaFxUtilTest extends ApplicationTest {

    private Button rootButton;
    private Label graphicLabel;
    private Label foreignLabel;

    @Override
    public void start(Stage stage) {
        rootButton = new Button("Click");
        graphicLabel = new Label("graphic");
        rootButton.setGraphic(graphicLabel);

        foreignLabel = new Label("outside");

        stage.setScene(new javafx.scene.Scene(new StackPane(rootButton, foreignLabel)));
        stage.show();
    }


    @Test
    void isButton_onButtonNode_returnsTrue() {
        assertTrue(JavaFxUtil.isButton(rootButton));
    }

    @Test
    void isButton_onNodeInsideButton_returnsTrue() {
        assertTrue(JavaFxUtil.isButton(graphicLabel));
    }

    @Test
    void isButton_onForeignNode_returnsFalse() {
        assertFalse(JavaFxUtil.isButton(foreignLabel));
    }

    @Test
    void isButton_onPlainObject_returnsFalse() {
        assertFalse(JavaFxUtil.isButton("just a string"));
    }
}