package de.uniks.stp25.settletp.controller.menu.components;

import javax.inject.Inject;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

/**
 * A simple, reusable confirmation dialog component that can be displayed on top of an
 * arbitrary {@link StackPane}. The dialog texts as well as the behaviour of the confirm and
 * cancel buttons can be configured via runtime parameters, allowing this component to be reused
 * for various confirmation scenarios throughout the application.
 *
 * Expected parameters (see {@link #render()}):
 *  parent       – the {@link StackPane} this dialog should be attached to
 *  title        – (optional) headline text
 *  message      – (optional) descriptive message
 *  confirmText  – (optional) label for the confirm button (default: "Confirm")
 *  cancelText   – (optional) label for the cancel button (default: "Cancel")
 *  onConfirm    – action executed after the confirm button is pressed
 *  onCancel     – action executed after the cancel button is pressed or the dialog is closed
 */
@Component(view = "ConfirmComponent.fxml")
public class ConfirmComponent extends StackPane {

    @FXML
    private Label titleLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button confirmButton;
    @FXML
    private Button cancelButton;

    // The actual dialog box inside the overlay (we bind its size proportionally)
    @FXML
    private javafx.scene.layout.VBox dialogBox;

    @Param("parent")
    public StackPane parentPane;
    @Param("title")
    public String title;
    @Param("message")
    public String message;
    @Param("confirmText")
    public String confirmText;
    @Param("cancelText")
    public String cancelText;
    @Param("onConfirm")
    public Runnable onConfirm;
    @Param("onCancel")
    public Runnable onCancel;

    @Inject
    public ConfirmComponent() {
        // required by Dagger / FulibFx
    }

    @OnRender
    public void render() {
        // Apply provided texts (fallback to sensible defaults)
        if (titleLabel != null) {
            titleLabel.setText(title != null ? title : "Confirm action");
        }
        if (messageLabel != null) {
            messageLabel.setText(message != null ? message : "Are you sure?");
        }
        if (confirmButton != null) {
            confirmButton.setText(confirmText != null ? confirmText : "Confirm");
        }
        if (cancelButton != null) {
            cancelButton.setText(cancelText != null ? cancelText : "Cancel");
        }

        // Attach to parent pane once rendered (if not already added by caller)
        if (parentPane != null && !parentPane.getChildren().contains(this)) {
            parentPane.getChildren().add(this);
            StackPane.setAlignment(this, javafx.geometry.Pos.CENTER);

            // Keep overlay the same size as parent for dimmed background
            this.prefWidthProperty().bind(parentPane.widthProperty());
            this.prefHeightProperty().bind(parentPane.heightProperty());

            // Make the actual dialog only occupy a fraction of the available space.
            if (dialogBox != null) {
                // e.g. 30 % der Breite und max. 25 % der Höhe
                dialogBox.maxWidthProperty().bind(parentPane.widthProperty().multiply(0.3));
                dialogBox.maxHeightProperty().bind(parentPane.heightProperty().multiply(0.25));
                // allow wrapping
                dialogBox.prefWidthProperty().bind(dialogBox.maxWidthProperty());
            }
        }

        // Register button actions
        if (confirmButton != null) {
            confirmButton.setOnAction(evt -> {
                removeFromParent();
                if (onConfirm != null) {
                    onConfirm.run();
                }
            });
        }

        if (cancelButton != null) {
            cancelButton.setOnAction(evt -> {
                removeFromParent();
                if (onCancel != null) {
                    onCancel.run();
                }
            });
        }
    }

    private void removeFromParent() {
        if (parentPane != null) {
            parentPane.getChildren().remove(this);
        }
    }
}
