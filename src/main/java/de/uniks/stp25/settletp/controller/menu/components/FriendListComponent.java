package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Component(view = "Friendslist.fxml")
public class FriendListComponent extends AnchorPane {

    @FXML
    private Text pendingText;
    @FXML
    ListView<User> pendingRequests;
    @FXML
    ListView<User> addableListView;
    @FXML
    private AnchorPane root;
    @FXML
    private Button backButton;
    @FXML
    private ImageView backIcon;
    @FXML
    private TextField searchField;
    @FXML
    private Button searchButton;
    @FXML
    private ImageView searchIcon;
    @FXML
    private ImageView menuIcon;
    @FXML
    private ScrollPane friendsScrollPane;
    @FXML
    public ListView<User> friendsList;
    @FXML
    private ScrollPane addableScrollPane;

    private boolean listVisible = false;
    public final Region clickBlocker = new Region();

    private final StringProperty searchText = new SimpleStringProperty("");

    private static Image BACK_ICON;
    private static Image SEARCH_ICON;


    @Inject
    public Provider<ChatUserComponent> menuUserComponentProvider;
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
    @Param("newMessages")
    ObservableList<User> newMessages;
    @Param("userList")
    ObservableList<User> allUserList;
    @Param("friends")
    ObservableList<Friend> userFriends;


    SortedList<User> sortedNonFriends;
    SortedList<User> sortedFriends;
    SortedList<User> sortedPendingFriends;


    FilteredList<User> friends;
    FilteredList<User> nonFriends;
    FilteredList<User> pendingFriends;

    @Inject
    public FriendListComponent() {
    }

    @OnRender
    public void initUsers() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        if (backIcon != null) {
            if (BACK_ICON == null) {
                BACK_ICON = new Image(MenuUserComponent.class
                    .getResource("/de/uniks/stp25/settletp/assets/buttons/back_button.png")
                    .toExternalForm()
                );
            }
            backIcon.setImage(BACK_ICON);
            backIcon.setStyle("-fx-background-color:  transparent;");
        }
        if (backButton != null) {
            backButton.setStyle(
                "-fx-background-color: transparent; -fx-padding: 0; -fx-border-width: 0;");
        }
        if (searchIcon != null) {
            if (SEARCH_ICON == null) {
                SEARCH_ICON = new Image(MenuUserComponent.class
                    .getResource("/de/uniks/stp25/settletp/assets/buttons/magnifying_glass.png")
                    .toExternalForm()
                );
            }
            searchIcon.setImage(SEARCH_ICON);
        }
        if (searchButton != null) {
            searchButton.setStyle(
                "-fx-background-color: transparent; -fx-padding: 0; -fx-border-width: 0;");
        }

        if (allUserList == null || userFriends == null) {
            System.out.println("User data not initialized");
            return;
        }

        nonFriends = new FilteredList<>(allUserList, isNonFriend(currentUserId));
        friends = new FilteredList<>(allUserList, isFriend(currentUserId));
        pendingFriends = new FilteredList<>(allUserList, isPending(currentUserId));

        searchText.addListener((obs, oldVal, newVal) -> {
            nonFriends.setPredicate(user ->
                isNonFriend(currentUserId).test(user) &&
                    user.name().toLowerCase().contains(newVal.toLowerCase())
            );
            friends.setPredicate(user ->
                isFriend(currentUserId).test(user) &&
                    user.name().toLowerCase().contains(newVal.toLowerCase())
            );
            pendingFriends.setPredicate(user ->
                isPending(currentUserId).test(user) &&
                    user.name().toLowerCase().contains(newVal.toLowerCase())
            );
        });

        userFriends.addListener((ListChangeListener<Friend>) change -> {
            nonFriends.setPredicate(isNonFriend(currentUserId));
            friends.setPredicate(isFriend(currentUserId));
            pendingFriends.setPredicate(isPending(currentUserId));
        });

        sortedNonFriends = new SortedList<>(nonFriends,
            Comparator.comparing(user -> user.name().toLowerCase()));
        sortedFriends = new SortedList<>(friends,
            Comparator.comparing(user -> user.name().toLowerCase()));
        sortedPendingFriends = new SortedList<>(pendingFriends,
            Comparator.comparing(user -> user.name().toLowerCase()));

        addableListView.setItems(sortedNonFriends);
        friendsList.setItems(sortedFriends);
        pendingRequests.setItems(sortedPendingFriends);

        addableListView.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setGraphic(null);
                } else {
                    MenuUserComponent component = app.initAndRender(
                        menuUserComponentProvider.get(),
                        Map.of("item", user,
                            "overlayPane", parentRoot,
                            "friend", userFriends,
                            "newMessages", newMessages)
                    );
                    setGraphic(component);
                }
            }
        });

        friendsList.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setGraphic(null);
                } else {
                    MenuUserComponent component = app.initAndRender(
                        menuUserComponentProvider.get(),
                        Map.of("item", user,
                            "overlayPane", parentRoot,
                            "friend", userFriends,
                            "newMessages", newMessages)
                    );
                    setGraphic(component);
                }
            }
        });

        pendingRequests.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setGraphic(null);
                } else {
                    MenuUserComponent component = app.initAndRender(
                        menuUserComponentProvider.get(),
                        Map.of("item", user,
                            "overlayPane", parentRoot,
                            "friend", userFriends,
                            "newMessages", newMessages)
                    );
                    setGraphic(component);
                }
            }
        });

        if (pendingRequests != null) {
            pendingRequests.visibleProperty().bind(Bindings.isNotEmpty(sortedPendingFriends));
            pendingRequests.managedProperty().bind(pendingRequests.visibleProperty());
        }
        if (pendingText != null) {
            pendingText.visibleProperty().bind(Bindings.isNotEmpty(sortedPendingFriends));
            pendingText.managedProperty().bind(pendingText.visibleProperty());
        }
    }

    private Predicate<User> isNonFriend(String currentUserId) {
        return user -> {
            if (user._id().equals(currentUserId)) {
                return false;
            }

            Optional<Friend> relation = userFriends.stream()
                .filter(friend ->
                    (friend.from().equals(currentUserId) && friend.to().equals(user._id())) ||
                        (friend.to().equals(currentUserId) && friend.from().equals(user._id()))
                )
                .findFirst();

            // Include if:
            // - no relation exists, OR
            // - it's a request sent by current user
            return relation.isEmpty() || (
                relation.get().status().equals("requested") &&
                    relation.get().from().equals(currentUserId)
            );
        };
    }

    private Predicate<User> isFriend(String currentUserId) {
        return user -> !user._id().equals(currentUserId) &&
            userFriends.stream().anyMatch(friend ->
                friend.status().equals("accepted") &&
                    ((friend.from().equals(currentUserId) && friend.to().equals(user._id())) ||
                        (friend.to().equals(currentUserId) && friend.from().equals(user._id())))
            );
    }

    private Predicate<User> isPending(String currentUserId) {
        return user -> !user._id().equals(currentUserId) &&
            userFriends.stream().anyMatch(friend ->
                friend.to().equals(currentUserId) &&
                    friend.from().equals(user._id()) &&
                    friend.status().equals("requested")
            );
    }

    private void handleSearch(ActionEvent actionEvent) {
        String query = searchField.getText();
        searchText.set(query != null ? query.trim() : "");

    }

    public void prepare() {
        createClickBlocker(parentRoot);
        setVisible(false);
        setManaged(false);
        parentRoot.getChildren().add(this);
        button.setOnAction(this::handleFriendListButton);
        burgerMenuButton.setOnAction(this::handleCloseChat);
    }

    public void setButtons() {
        backButton.setOnAction(this::handleCloseChat);
        searchButton.setOnAction(this::handleSearch);
    }

    private void handleCloseChat(ActionEvent actionEvent) {
        closeMenu();
    }

    private void createClickBlocker(StackPane pane) {
        clickBlocker.setStyle("-fx-background-color: rgba(0, 0, 0, 0.0);");
        clickBlocker.setMouseTransparent(true);
        clickBlocker.setPickOnBounds(true);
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
        // Align this menu to the top-right corner
        StackPane.setAlignment(this, Pos.TOP_RIGHT);
        // Limit menu height to at most 65% of parent height
        this.prefHeightProperty().bind(parentRoot.heightProperty().multiply(0.65));
        this.maxHeightProperty().bind(parentRoot.heightProperty().multiply(0.65));
        this.setTranslateX(this.getPrefWidth());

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
        slideOut.setToX(this.getPrefWidth());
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
}