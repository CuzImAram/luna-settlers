package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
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
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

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
    @FXML public VBox friendsList;
    @FXML private ScrollPane addableScrollPane;
    @FXML private VBox addableList;

    private boolean listVisible = false;
    public final Region clickBlocker = new Region();
    private double menuWidth = 300;

    @Inject
    public Provider<MenuUserComponent> menuUserComponentProvider;
    @Inject
    public WebSocketClient webSocketClient;
    @Inject
    public UserService userService;
    @Inject
    public FriendsService friendsService;
    @Inject
    public Subscriber subscriber;
    @Inject
    public FxFor fxFor;

    @Inject
    public FulibFxApp app;

    @Inject
    public TokenProvider tokenProvider;


    @Param("parent")
    public StackPane parentRoot;
    @Param("button")
    public Button button;
    @Param("userList")
    ObservableList<User> userList;
    @Param("friends")
    ObservableList<Friend> userFriends;

    FilteredList<User> filteredUserList;
    SortedList<User> sortedUserList;

    FilteredList<User> friends;
    FilteredList<User> nonFriends;

    @Inject
    public FriendListComponent() {
        this.setStyle("-fx-background-color: white;");
    }

    @OnRender
    public void initUsers() {
        // Filter users: exclude current user and users who are already friends
        filteredUserList = new FilteredList<>(userList, user ->
                !user._id().equals(tokenProvider.getCurrentUser()._id()) &&
                        userFriends.stream().noneMatch(friend -> friend._id().equals(user._id()))
        );

        // Sort alphabetically
        sortedUserList = new SortedList<>(filteredUserList, Comparator.comparing(user -> user.name().toLowerCase()));

        // Render UI
        fxFor.of(
                addableList,
                sortedUserList,
                menuUserComponentProvider,
                (menuUserComponent, user) -> menuUserComponent.overlayPane = parentRoot
        ).disposable();
    }

    private boolean isNotFriend(User user) {
                                  return false;
    }

    private boolean isFriend(User user) {
        return false;
    }

    private void handleSearch(MouseEvent mouseEvent) {
        String searchText = searchField.getText().trim().toLowerCase();
    }



    public void prepare() {
        createClickBlocker(parentRoot);
        setTranslateX(prefWidth(-1));
        setVisible(false);
        setManaged(false);
        parentRoot.getChildren().add(this);
        button.setOnAction(this::handleFriendListButton);
    }

    public void setButtons() {
        backButton.setOnMouseClicked(this::handleCloseChat);
        searchButton.setOnAction(this::handleSearch);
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

        clickBlocker.setOnMouseClicked(event -> {
            if (!this.getBoundsInParent().contains(event.getX(), event.getY())) {
                closeMenu();
            }
        });

        pane.getChildren().add(clickBlocker);
    }

    private void openMenu() {
        if (parentRoot != null) {
            menuWidth = parentRoot.getWidth() / 2;
        }

        this.setPrefWidth(menuWidth);
        this.setMaxWidth(menuWidth);
        this.setMinWidth(menuWidth);
        this.setTranslateX(menuWidth);

        clickBlocker.setMouseTransparent(false);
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
        clickBlocker.setMouseTransparent(true);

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

    private void handleSearch(ActionEvent actionEvent) {
        // implement search logic here
    }
}