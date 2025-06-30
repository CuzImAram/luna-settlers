package de.uniks.stp25.settletp.controller.menu.components;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

/**
 * A simple, reusable confirmation dialog component that can be displayed on top of an arbitrary
 * {@link StackPane}. The dialog texts as well as the behaviour of the confirmation and cancel
 * buttons can be configured via runtime parameters, allowing this component to be reused for
 * various confirmation scenarios throughout the application.
 * <p>
 * Expected parameters (see {@link #render()}): parent       &ndash; the {@link StackPane} this
 * dialog should be attached to title        &ndash; (optional) headline text message      &ndash;
 * (optional) descriptive message confirmText  &ndash; (optional) label for the confirm button
 * (default: "Confirm") cancelText   &ndash; (optional) label for the cancel button (default:
 * "Cancel") onConfirm    &ndash; action executed after the confirm button is pressed onCancel
 * &ndash; action executed after the cancel button is pressed or the dialog is closed
 */
@Component(view = "ConfirmComponent.fxml")
public class ConfirmComponent extends StackPane {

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

    // Drag offset for moving the dialog
    private double dragOffsetX;
    private double dragOffsetY;

    @Inject
    public ConfirmComponent() {
        // required by Dagger / FulibFx
    }

    @OnRender
    public void render() {
        // Apply provided texts (fallback to sensible defaults)
        if (messageLabel != null) {
            messageLabel.setText(message != null ? message : "Are you sure?");
        }
        if (confirmButton != null) {
            confirmButton.setText(confirmText != null ? confirmText : "Confirm");
        }
        if (cancelButton != null) {
            cancelButton.setText(cancelText != null ? cancelText : "Cancel");
        }

        // Attach to the parent pane once rendered (if not already added by caller)
        if (parentPane != null && !parentPane.getChildren().contains(this)) {
            parentPane.getChildren().add(this);
            StackPane.setAlignment(this, javafx.geometry.Pos.CENTER);

            // Keep overlay the same size as the parent for dimmed background
            this.prefWidthProperty().bind(parentPane.widthProperty());
            this.prefHeightProperty().bind(parentPane.heightProperty());

            // Constrain dialogBox to its preferred size
            if (dialogBox != null) {
                dialogBox.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            }

            // Enable dragging of the dialog box
            if (dialogBox != null) {
                dialogBox.setOnMousePressed(evt -> {
                    // record cursor's offset inside the dialog using translateX/Y
                    dragOffsetX = evt.getSceneX() - dialogBox.getTranslateX();
                    dragOffsetY = evt.getSceneY() - dialogBox.getTranslateY();
                    evt.consume();
                });
                dialogBox.setOnMouseDragged(evt -> {
                    // move dialog to new location via translateX/Y
                    double newX = evt.getSceneX() - dragOffsetX;
                    double newY = evt.getSceneY() - dragOffsetY;
                    dialogBox.setTranslateX(newX);
                    dialogBox.setTranslateY(newY);
                    evt.consume();
                });
            }
        }

        // Register button actions
        if (confirmButton != null) {
            confirmButton.setDefaultButton(true);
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
