package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import javafx.animation.TranslateTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.controller.SubComponent;

@Component(view = "BurgerMenu.fxml")
public class BurgerMenuComponent extends VBox {

    private boolean menuVisible = false;

    @FXML
    public VBox entryListBox;
    @FXML
    public Button friendListButton;
    @FXML
    public Button changeIconButton;
    @FXML
    public Label statusLabel;

    // click blocker is used to register a click next to the burger menu
    public Region clickBlocker = new Region();

    public CompositeDisposable disposables = new CompositeDisposable();

    @Inject
    TokenProvider tokenProvider;
    @Inject
    UserService userService;

    @Inject
    @SubComponent
    public AvatarPickerComponent avatarPickerComponent;

    // stored references for positioning
    private Button menuButton;
    private StackPane parentPane;

    @Inject
    public BurgerMenuComponent() {
    }


    /**
     * Prepares the burger menu component. This method is called in the parent controller
     *
     * @param pane   the basic pane of the parent controller
     * @param button the button that opens the menu
     */
    public void prepare(StackPane pane, Button button) {
        this.parentPane = pane;
        this.menuButton = button;

        createClickBlocker(pane);
        pane.getChildren().add(this);
        // pin to top right corner of the screen
        StackPane.setAlignment(this, Pos.TOP_RIGHT);
        // hide menu initially
        this.setVisible(false);
        this.setManaged(false);
        button.setOnAction(this::handleBurgerMenuButton);
        //  init status label
        statusLabel.setOnMouseClicked(this::handleStatusLabelClick);
        User currentUser = tokenProvider.getCurrentUser();
        statusLabel.setText("Status: " + (currentUser != null ? currentUser.status() : "unknown"));

        // create a property to receive avatar selections
        StringProperty avatarSelection = new SimpleStringProperty();
        avatarSelection.addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                User curr = tokenProvider.getCurrentUser();
                userService.setAvatar(curr, newVal).subscribe();
            }
        });

        avatarPickerComponent.prepare(
                pane,
                changeIconButton,
                avatarSelection,
                true
        );
    }

    /**
     * Closes the menu and sets the visibility to false.
     */
    private void closeMenu() {
        // disable click blocker to prevent blocking the menu
        clickBlocker.setDisable(true);

        // translate animation (outside slide)
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200),
                this);
        slideOut.setToX(this.getPrefWidth());
        slideOut.setOnFinished(e -> {
            this.setVisible(false);
            this.setManaged(false);
        });
        slideOut.play();

        disposables.clear();
        this.menuVisible = false;
    }

    /**
     * Opens the menu and sets the position of the menu to the button.
     */
    private void openMenu() {
        // enable click blocker
        clickBlocker.setDisable(false);
        // show menu immediately to allow layout
        this.setVisible(true);
        this.setManaged(true);

        // set dimensions
        double menuWidth = prefWidth(-1) > 0 ? prefWidth(-1) : 200;
        double margin    = 10;

        // slide in from the right
        setTranslateX(menuWidth + margin);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200),
                this);
        slideIn.setToX(0);
        slideIn.play();

        menuVisible = true;
    }

    /**
     * Creates a click blocker for the given pane. This is a region that will block
     *
     * @param pane pane of the parent controller
     */
    public void createClickBlocker(StackPane pane) {
        pane.getChildren().add(this.clickBlocker);
        this.clickBlocker.setOnMouseClicked(this::handleClickBlocker);
        this.clickBlocker.setDisable(true);
    }

    private void handleClickBlocker(MouseEvent mouseEvent) {
        closeMenu();
    }

    private void handleBurgerMenuButton(ActionEvent actionEvent) {
        if (menuVisible) {
            closeMenu();
        } else {
            openMenu();
        }
    }

    /**
     * Handler for status label clicks. Toggles the user status between online and offline.
     *
     * @param event mouse event that was triggered
     */
    @FXML
    public void handleStatusLabelClick(MouseEvent event) {
        // Read current status directly from the label text
        String current = statusLabel.getText().replace("Status: ", "").trim();
        Status newStatus = "online".equalsIgnoreCase(current) ? Status.OFFLINE : Status.ONLINE;

        // Send REST toggle
        userService.setStatus(tokenProvider.getCurrentUser(), newStatus).subscribe();
    }


    // make Status Label accessible
    public Label getStatusLabel() { return statusLabel; }

}
