package de.uniks.stp25.settletp.controller.ingame.components;

import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Abstract base class for all visual board elements (tiles, harbors, roads, etc.). Encapsulates
 * common behaviour like hover/click handling that every element should inherit.
 */
public abstract class BoardElementComponent extends StackPane {

    /**
     * Convenience helper that displays a simple JavaFX information dialog. Can be used by all board
     * elements to present basic details when clicked.
     *
     * @param header  short header text (may be {@code null})
     * @param content main information to display (may be {@code null})
     */
    protected void openInfoDialog(String header, String content) {
        javafx.application.Platform.runLater(() -> {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION);
            alert.setTitle("Element Details");
            alert.setHeaderText(header);
            alert.setContentText(content);
            alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
            alert.show();
        });
    }

    /**
     * Hook for subclasses to (re-)render their visuals. Called by controllers after the model
     * parameters were set or updated. Implementations should be idempotent and cheap.
     */
    public abstract void render();
}
