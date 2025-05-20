package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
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
import org.jetbrains.annotations.NotNull;

/**
 * JavaFX component for selecting a predefined avatar.
 */
@Component(view = "AvatarPicker.fxml")
public class AvatarPickerComponent extends StackPane {

    @FXML
    private GridPane avatarGrid; // used to display the avatar buttons in a matrix like structure
    @FXML
    private Button cancelButton;
    @FXML
    private Region blocker;
    @FXML
    private VBox container;

    public static final Image DEFAULT_AVATAR =
        new Image(Objects.requireNonNull(AvatarPickerComponent.class.getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"
        )));

    private String selectedAvatarBase64;
    private Button previewButton;
    private StringProperty onSelectCallback;
    private Boolean isBurgerMenuComponent;

    @Inject
    TokenProvider tokenProvider;
    @Inject
    UserService userService;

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
        // get a list of all avatars
        List<String> avatars = AvatarUtil.getAvatarResourcePaths();
        int cols = 5;
        int row = 0, col = 0;
        for (String path : avatars) {
            // skip generic default avatar
            if (path.endsWith("default_avatar.png")) {
                continue;
            }
            // load image from path
            Image img = new Image(
                Objects.requireNonNull(
                    getClass().getResourceAsStream(path)), 60, 60, true, true
            );
            // create a new button for each avatar to choose them
            Button btn = createAvatarButton(path, img);
            avatarGrid.add(btn, col, row);
            col++;
            if (col >= cols) {
                col = 0;
                row++;
            }
        }

        // blocker catches clicks to prevent interaction with the underlying UI
        blocker.setOnMouseClicked(e -> {
            cancelSelection();
        });
    }

    /**
     * Handles the cancel button click event.
     *
     * @param event the action event
     */
    @FXML
    private void handleCancelButton(ActionEvent event) {
        cancelSelection();
    }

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
        StringProperty onSelect,
        Boolean isBurgerMenuComponent) {
        this.onSelectCallback = onSelect;
        this.previewButton = button;
        this.isBurgerMenuComponent = isBurgerMenuComponent;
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

        // Initialize preview button with current user avatar, if present
        User currentUser = tokenProvider.getCurrentUser();
        if (currentUser != null && currentUser.avatar() != null && !currentUser.avatar().isEmpty()) {
            Image initImg = new Image(currentUser.avatar(), 30, 30, true, true);
            fillPreviewButton(initImg);
        }

        // toggle on button click
        button.setOnAction(e -> {
            if (this.isVisible()) {
                closeOverlay();
            } else {
                openOverlay();
            }
        });
    }

    @NotNull
    private Button createAvatarButton(String path, Image img) {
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
            fillPreviewButton(img);
            // notify listener
            if (this.onSelectCallback != null) {
                this.onSelectCallback.set(selectedAvatarBase64);
            }
            // update selection to rest backend
            User curr = tokenProvider.getCurrentUser();
            if (curr != null) {
                userService.setAvatar(curr, selectedAvatarBase64).subscribe();
            }
            closeOverlay();
        });
        return btn;
    }

    /**
     * Updates the preview button to display the provided image and applies selection highlighting
     * styles.
     *
     * @param img the image to be displayed on the preview button
     */
    private void fillPreviewButton(Image img) {
        if (previewButton == null) {
            return;
        }

        ImageView previewIv = new ImageView(img);
        previewIv.setFitWidth(30);
        previewIv.setFitHeight(30);
        previewIv.setPreserveRatio(true);
        previewButton.setGraphic(previewIv);
        // highlight selection if not in burger menu
        if (!isBurgerMenuComponent) {
            previewButton.setStyle(
                    "-fx-background-color: transparent; " +
                            "-fx-border-color: #39A7DF; " +
                            "-fx-border-width: 2; " +
                            "-fx-border-radius: 4;"
            );
        }
    }

    /**
     * Cancels the current avatar selection process by resetting the callback value, updating the
     * preview button to default settings, and closing the overlay.
     * <p>
     * This method performs the following actions: - Sets the `onSelectCallback` to an empty string,
     * indicating no avatar is selected. - Updates the preview button to use the default avatar
     * image. - Closes the selection overlay by making it invisible and unmanaged in the UI.
     */
    private void cancelSelection() {
        onSelectCallback.set("");
        fillPreviewButton(DEFAULT_AVATAR);
        closeOverlay();
    }

    /**
     * Opens the avatar picker overlay by making the component visible and managed within the UI
     * layout. This method ensures the overlay is displayed and can be interacted with.
     */
    private void openOverlay() {
        this.setVisible(true);
        this.setManaged(true);
    }

    /**
     * Closes the avatar picker overlay by making the component invisible and unmanaged within the
     * user interface. This ensures that the overlay is hidden and no longer occupies space in the
     * UI layout.
     */
    private void closeOverlay() {
        this.setVisible(false);
        this.setManaged(false);
    }
}