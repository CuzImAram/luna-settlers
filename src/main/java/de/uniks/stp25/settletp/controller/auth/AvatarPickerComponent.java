package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.util.AvatarUtil;
import java.util.List;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;

/**
 * JavaFX component for selecting a predefined avatar.
 */
@Component(view = "AvatarPicker.fxml")
public class AvatarPickerComponent extends StackPane {

    @FXML
    private GridPane avatarGrid;
    @FXML
    private Button cancelButton;
    @FXML
    private Region blocker;
    @FXML
    private VBox container;

    private String selectedAvatarBase64;
    private Button previewButton;
    private Consumer<String> onSelectCallback;

    @Inject
    public AvatarPickerComponent() {
        // hide overlay by default
        this.setVisible(false);
        this.setManaged(false);
    }

    /**
     * Called by FXMLLoader after FXML is loaded. Initializes avatar grid and cancel button.
     */
    @OnRender
    public void initialize() {
        List<String> avatars = AvatarUtil.getAvatarResourcePaths();
        int cols = 5;
        int row = 0, col = 0;
        for (String path : avatars) {
            Image img = new Image(
                getClass().getResourceAsStream(path), 60, 60, true, true
            );
            ImageView iv = new ImageView(img);
            Button btn = new Button();
            String filename = path.substring(path.lastIndexOf('/') + 1);
            String idName =
                filename.contains(".") ? filename.substring(0, filename.lastIndexOf('.'))
                    : filename;
            btn.setId("avatar-" + idName);
            btn.setGraphic(iv);
            btn.setStyle("-fx-background-color: transparent;");
            btn.setOnAction(e -> {
                // store selected avatar as Base64 data URI from resource
                selectedAvatarBase64 = AvatarUtil.getBase64AvatarFromResource(path);
                // update preview graphic
                if (previewButton != null) {
                    ImageView previewIv = new ImageView(img);
                    previewIv.setFitWidth(30);
                    previewIv.setFitHeight(30);
                    previewIv.setPreserveRatio(true);
                    previewButton.setGraphic(previewIv);
                    // highlight selection
                    previewButton.setStyle(
                        "-fx-background-color: transparent; " +
                            "-fx-border-color: #39A7DF; " +
                            "-fx-border-width: 2; " +
                            "-fx-border-radius: 4;"
                    );
                }
                // notify listener
                if (this.onSelectCallback != null) {
                    this.onSelectCallback.accept(selectedAvatarBase64);
                }
                closeOverlay();
            });
            avatarGrid.add(btn, col, row);
            col++;
            if (col >= cols) {
                col = 0;
                row++;
            }
        }
        cancelButton.setOnAction(e -> closeOverlay());
        // blocker catches clicks to prevent interaction with underlying UI
        blocker.setOnMouseClicked(e -> closeOverlay());
        // ensure container centered within overlay
        StackPane.setAlignment(container, Pos.CENTER);
    }

    // remove stage-level close; not used in overlay mode
    // private void closeDialog() { ... }

    /**
     * Prepares this component as an overlay on the given stack pane. Clicking the trigger button
     * opens/closes the picker and invokes the onSelect callback upon avatar selection.
     *
     * @param pane     container where this component is added
     * @param button   trigger button to toggle picker
     * @param onSelect callback with Base64 Data URI when an avatar is selected
     */
    public void prepare(javafx.scene.layout.StackPane pane,
        javafx.scene.control.Button button,
        Consumer<String> onSelect) {
        this.onSelectCallback = onSelect;
        this.previewButton = button;
        // add overlay component once
        pane.getChildren().add(this);
        // unbind any previous size bindings to avoid bound-value exceptions
        if (this.prefWidthProperty().isBound()) {
            this.prefWidthProperty().unbind();
        }
        if (this.prefHeightProperty().isBound()) {
            this.prefHeightProperty().unbind();
        }
        if (blocker.prefWidthProperty().isBound()) {
            blocker.prefWidthProperty().unbind();
        }
        if (blocker.prefHeightProperty().isBound()) {
            blocker.prefHeightProperty().unbind();
        }
        // bind to parent size so overlay covers entire pane
        this.prefWidthProperty().bind(pane.widthProperty());
        this.prefHeightProperty().bind(pane.heightProperty());
        // bind blocker to parent size to block clicks
        blocker.prefWidthProperty().bind(pane.widthProperty());
        blocker.prefHeightProperty().bind(pane.heightProperty());
        // ensure centered alignment over the parent StackPane
        javafx.geometry.Pos center = javafx.geometry.Pos.CENTER;
        javafx.scene.layout.StackPane.setAlignment(this, center);
        // toggle on button click
        button.setOnAction(e -> {
            if (this.isVisible()) {
                closeOverlay();
            } else {
                openOverlay();
            }
        });
    }

    private void openOverlay() {
        this.setVisible(true);
        this.setManaged(true);
    }

    private void closeOverlay() {
        this.setVisible(false);
        this.setManaged(false);
    }

    /**
     * Returns the selected avatar as a Base64 data URI.
     */
    public String getSelectedAvatarBase64() {
        return this.selectedAvatarBase64;
    }
}