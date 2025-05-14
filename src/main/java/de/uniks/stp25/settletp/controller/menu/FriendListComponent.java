package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.UserService;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.fulib.fx.annotation.controller.Component;

import javax.inject.Inject;

@Component(view = "Friendslist.fxml")
public class FriendListComponent extends AnchorPane {
    @FXML private AnchorPane root;
    @FXML private Button backButton;
    @FXML private ImageView backIcon;
    @FXML private TextField searchField;
    @FXML private Button searchButton;
    @FXML private ImageView searchIcon;
    @FXML private ImageView menuIcon;
    @FXML private ScrollPane friendsScrollPane;
    @FXML private VBox friendsList;
    @FXML private ScrollPane addableScrollPane;
    @FXML private VBox addableList;

    private boolean listVisible = false;
    public final Region clickBlocker = new Region();
    private StackPane parentRoot; // Store reference to root
    private double menuWidth = 300; // default fallback


    @Inject
    WebSocketClient webSocketClient;
    @Inject
    UserService userService;

    @Inject
    public FriendListComponent() {
        this.setStyle("-fx-background-color: white;");
    }

    public void prepare(StackPane root, Button button) {
        this.parentRoot = root;
        createClickBlocker(root);
        setTranslateX(prefWidth(-1));
        setVisible(false);
        setManaged(false);
        root.getChildren().add(this);
        button.setOnAction(this::handleFriendListButton);
    }

    public void initUser(){

    }
    private void handleCloseChat(MouseEvent mouseEvent) {
        closeMenu();
    }

    private void createClickBlocker(StackPane pane) {
        clickBlocker.setStyle("-fx-background-color: rgba(0, 0, 0, 0.0);");
        clickBlocker.setMouseTransparent(true);
        clickBlocker.setPickOnBounds(true);
        clickBlocker.setManaged(false);
        clickBlocker.prefWidthProperty().bind(pane.widthProperty());
        clickBlocker.prefHeightProperty().bind(pane.heightProperty());

        // Intercepts clicks outside the list
        clickBlocker.setOnMouseClicked(event -> {
            if (!this.getBoundsInParent().contains(event.getX(), event.getY())) {
                closeMenu();
            }
        });

        pane.getChildren().add(clickBlocker);
    }

    private void handleClickBlocker(MouseEvent mouseEvent) {
        closeMenu();
    }

    private void openMenu() {
        if (parentRoot != null) {
            menuWidth = parentRoot.getWidth() / 2;
        }

        this.setPrefWidth(menuWidth);
        this.setMaxWidth(menuWidth);
        this.setMinWidth(menuWidth);
        this.setTranslateX(menuWidth); // start offscreen

        clickBlocker.setMouseTransparent(false); // Enable click blocking
        clickBlocker.toFront();
        this.toFront();

        this.setTranslateY(0);
        this.setVisible(true);
        this.setManaged(true);

        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200), this);
        slideIn.setToX(0);
        slideIn.play();

        this.listVisible = true;
    }

    private void closeMenu() {
        clickBlocker.setMouseTransparent(true); // Disable click blocking

        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200), this);
        slideOut.setToX(menuWidth);
        slideOut.setOnFinished(e -> {
            this.setVisible(false);
            this.setManaged(false);
        });
        slideOut.play();

        this.listVisible = false;
    }

    private void handleFriendListButton(ActionEvent actionEvent) {
        if (!listVisible) {
            openMenu();
        } else {
            closeMenu();
        }
    }

    public void setButtons() {
        backButton.setOnMouseClicked(this::handleCloseChat);
        searchButton.setOnAction(this::handleSearch);
    }

    private void handleSearch(ActionEvent actionEvent) {
        // implement search logic here
    }
}