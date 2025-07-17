package de.uniks.stp25.settletp.controller.menu;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.CreateGameComponent;
import de.uniks.stp25.settletp.controller.menu.components.DirectMessageComponent;
import de.uniks.stp25.settletp.controller.menu.components.FriendListComponent;
import de.uniks.stp25.settletp.controller.menu.components.GamesComponent;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.controller.menu.components.SettingsComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.FriendsService;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.services.rest.GroupsService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Comparator;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Popup;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers")
@Controller
public class MainLobbyController extends SimpleController {

    public static final AppLogger log = AppLogger.of(MainLobbyController.class);

    @FXML
    public ListView<User> playersListView;
    @FXML
    public ListView<Game> openGamesListView;
    @FXML
    public ListView<Game> runningGamesListView;
    @FXML
    public StackPane overlayPane;
    @FXML
    public Label welcomeLabel;
    @FXML
    public Button openSetingsButton;
    @FXML
    public Button createGameButton;
    @FXML
    public Button logoutButton;
    @FXML
    public Button burgerMenuButton;
    @FXML
    public Label openLabel;
    @FXML
    public Label runningLabel;
    @FXML
    public CheckBox searchButton;
    @FXML
    public StackPane searchPane;

    TextField searchField = new TextField();
    Label gameHeaderLabel = new Label("Games");

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public Provider<FriendListComponent> friendListComponentProvider;
    @Inject
    public Provider<CreateGameComponent> createGameComponentProvider;
    @Inject
    public Provider<SettingsComponent> settingsControllerProvider;
    @Inject
    public FulibFxApp app;
    @Inject
    Provider<DirectMessageComponent> directMessageComponentProvider;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public GameService gameService;
    @Inject
    public UserService userService;
    @Inject
    FriendsService friendsService;
    @Inject
    GroupsService groupsService;
    @Inject
    public SoundService soundService;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    AuthService authService;
    @Inject
    public Provider<GamesComponent> gamesComponentProvider;
    @Inject
    public Provider<MainLobbyPlayersComponent> playersComponentProvider;

    public final ObservableList<User> users = FXCollections.observableArrayList();
    public final ObservableList<Game> gamesList = FXCollections.observableArrayList();
    public final ObservableList<Friend> friendList = FXCollections.observableArrayList();

    BurgerMenuComponent burgerMenuComponent;
    CreateGameComponent createGameComponent;

    private final Popup settingsPopup = new Popup();
    private SettingsComponent settingsComponent;
    private javafx.beans.value.ChangeListener<Number> stageWidthListener;
    private javafx.beans.value.ChangeListener<Number> stageHeightListener;

    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
        // stage formatting
        disposables.subscribe(
            this.userService.updateUser(tokenProvider.getCurrentUser()._id(), null, "online", null,
                null).observeOn(fx_Scheduler).subscribe(
                user -> log.info("Login", "Set status to online for user: {}", user._id()),
                throwable -> log.error("Login", "Failed to update user", throwable)));
    }

    @OnRender
    public void render() {
        app.stage().setResizable(true);
        if (!Constants.DEV_MODE) {
            app.stage().setMaximized(true);

        }
    }

    @OnRender
    public void renderSearch() {
        searchField.setMaxWidth(Double.MAX_VALUE);
        searchField.setMaxHeight(Double.MAX_VALUE);

        searchField.setVisible(false);
        searchField.setManaged(false);

        gameHeaderLabel.setFont(new Font(32));
        searchField.getStyleClass().add("searchField");

        searchPane.getChildren().addAll(searchField, gameHeaderLabel);
        searchButton.setOnAction(this::handleSearchButton);
    }

    private void handleSearchButton(ActionEvent event) {
        // Toggle if Label or TextField shows up, when clicking the search-icon
        boolean search = searchButton.isSelected();
        renderGames();

        if (search) {
            searchField.setVisible(true);
            searchField.setManaged(true);

            gameHeaderLabel.setVisible(false);
            gameHeaderLabel.setManaged(false);

            searchField.requestFocus();
        } else {
            searchField.setVisible(false);
            searchField.setManaged(false);

            openGamesListView.setManaged(true);
            openLabel.setVisible(true);
            openLabel.setManaged(true);

            runningGamesListView.setManaged(true);
            runningLabel.setVisible(true);
            runningLabel.setManaged(true);

            gameHeaderLabel.setVisible(true);
            gameHeaderLabel.setManaged(true);
        }
    }

    @OnRender(1)
    public void prepareBurgerMenu() {
        burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent,
            Map.of("parent", overlayPane, "button", burgerMenuButton));
        burgerMenuComponent.prepare();
    }


    /**
     * Sets the name at the top of the screen
     */
    @OnRender(3)
    public void prepareWelcomeLabel() {
        welcomeLabel.setText("Welcome, " + tokenProvider.getCurrentUser().name());
    }


    /**
     * updates the list of Games.
     */
    @OnRender
    public void connectGamesToWS() {
        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.gameEvents(gameEvent -> gameEvent.data() != null),
                // Ensure uniqueness: replace existing instances with same id first
                addEvt -> {
                    Game newGame = addEvt.data();
                    gamesList.removeIf(g -> g._id().equals(newGame._id()));
                    gamesList.add(newGame);
                },
                updateEvt -> {
                    gamesList.removeIf(game -> game._id().equals(updateEvt.data()._id()));
                    gamesList.add(updateEvt.data());
                },
                removeEvt -> gamesList.removeIf(game -> game._id().equals(removeEvt.data()._id())),
                error -> Dialog.error(error, "updating Games failed")
            )
        );

        // After the WebSocket subscription is active, perform an immediate synchronisation
        // with the current backend state to catch any changes that happened between the initial
        // REST snapshot and the WS connection (or events that were lost).
        subscriber.subscribe(
            this.gameService.getGames()
                .observeOn(fx_Scheduler)
                .subscribe(serverGames -> {
                        // Remove games that no longer exist
                        gamesList.removeIf(local -> serverGames.stream()
                            .noneMatch(srv -> srv._id().equals(local._id())));

                        // Add or replace games from server response
                        serverGames.forEach(srv -> {
                            gamesList.removeIf(local -> local._id().equals(srv._id()));
                            gamesList.add(srv);
                        });
                    },
                    error -> log.warn("Lobby", "Could not resync games list: {}",
                        error.getMessage())
                )
        );
    }

    @OnInit
    public void initFriends() {
        subscriber.subscribe(
            this.friendsService.getFriends(tokenProvider.getCurrentUser()._id(), "requested")
                .observeOn(fx_Scheduler).subscribe(friendList::addAll));
    }


    @OnInit
    public void initGames() {
        subscriber.subscribe(
            this.gameService.getGames().observeOn(fx_Scheduler).subscribe(gamesRes -> {
                    this.gamesList.addAll(gamesRes);
                    log.info("Lobby", "Loaded Games");
                }, error -> log.error("Lobby", error.getMessage())

            ));
    }

    @OnInit
    public void initUsers() {
        subscriber.subscribe(
            this.userService.getUsers().observeOn(fx_Scheduler).subscribe(usersRes -> {
                this.users.addAll(usersRes);
                log.info("Lobby", "Loaded Users");
            }, error -> log.error("Lobby", error.getMessage())));
    }

    @OnRender
    public void renderGames() {
        if (!searchButton.isSelected()) {
            configureListView((App) app,
                openGamesListView,
                gamesList.filtered(game -> !game.started()),
                game -> app.initAndRender(gamesComponentProvider.get(),
                    Map.of("item", game, "overlayPane", overlayPane)),
                Comparator.comparing(Game::createdAt).reversed());

            configureListView((App)
                    app,
                runningGamesListView,
                gamesList.filtered(Game::started),
                game -> app.initAndRender(gamesComponentProvider.get(),
                    Map.of("item", game, "overlayPane", overlayPane)),
                Comparator.comparing(Game::createdAt).reversed());
        } else {
            FilteredList<Game> filteredList = new FilteredList<>(gamesList);

            filterList(filteredList);

            configureListView((App) app,
                openGamesListView,
                filteredList.filtered(game -> !game.started()),
                game -> app.initAndRender(gamesComponentProvider.get(),
                    Map.of("item", game, "overlayPane", overlayPane)),
                Comparator.comparing(Game::createdAt).reversed());

            configureListView((App) app,
                runningGamesListView,
                filteredList.filtered(Game::started),
                game -> app.initAndRender(gamesComponentProvider.get(),
                    Map.of("item", game, "overlayPane", overlayPane)),
                Comparator.comparing(Game::createdAt).reversed());
        }
    }

    /**
     * get the player from the server, sorts them and shows them in the list
     */
    @OnRender
    public void renderPlayers() {
        configureListView((App) app, playersListView, users,
            user -> app.initAndRender(playersComponentProvider.get(),
                Map.of("player", user, "friends", friendList)),
            Comparator.comparing(User::status, Comparator.reverseOrder())
                .thenComparing((u1, u2) -> u1.name().compareToIgnoreCase(u2.name())));
    }


    /**
     * updates the list of players.
     */
    @OnRender
    public void connectPlayersToWS() {
        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.userEvents(userEvent -> userEvent.data() != null),
                addEvt -> users.add(addEvt.data()),
                updateEvt -> {
                    users.removeIf(user -> user._id().equals(updateEvt.data()._id()));
                    users.add(updateEvt.data());
                },
                removeEvt -> users.removeIf(user -> user._id().equals(removeEvt.data()._id())),
                error -> Dialog.error(error, "updating player failed")
            )
        );
    }

    @OnRender()
    public void openSettings() {
        log.info("MLC", "Open Settings");

        settingsComponent = app.initAndRender(settingsControllerProvider.get());
        settingsPopup.getContent().add(settingsComponent);

        // set popup size to 40% screen width and height
        settingsComponent.setPrefWidth(app.stage().getWidth() * 0.4);
        settingsComponent.setPrefHeight(app.stage().getHeight() * 0.4);

        // update automatically – store listeners so they can be removed later
        stageWidthListener = (obs, oldVal, newVal) -> settingsComponent.setPrefWidth(
            newVal.doubleValue() * 0.4);
        stageHeightListener = (obs, oldVal, newVal) -> settingsComponent.setPrefHeight(
            newVal.doubleValue() * 0.4);

        app.stage().widthProperty().addListener(stageWidthListener);
        app.stage().heightProperty().addListener(stageHeightListener);

        // add button event for displaying chat
        openSetingsButton.setOnAction(event -> {
            Bounds bounds = openSetingsButton.localToScreen(openSetingsButton.getBoundsInLocal());
            double x =
                bounds.getMinX() + 2; // add two pixels so macOS can render the popup correctly
            double y = bounds.getMaxY(); // directly below button
            // set popup to auto disappear when opened by button
            settingsPopup.setAutoHide(true);
            // stop automatically vanishing the chat preview
            settingsPopup.show(app.stage(), x, y);
        });
    }


    @FXML
    public void handleCreateGameButton() {
        disableCreateGameButton(true);
        createGameComponent = createGameComponentProvider.get();
        app.initAndRender(createGameComponent, Map.of("mainLobbyController", this));
        overlayPane.getChildren().add(createGameComponent);
        // Ensure the new component gets keyboard focus
        Platform.runLater(createGameComponent.gameNameField::requestFocus);
    }

    public void disableCreateGameButton(boolean disable) {
        createGameButton.setDisable(disable);
    }

    @OnDestroy
    public void destroyController() {

        super.dispose();
        subscriber.dispose();
        if (app != null && app.stage() != null && app.stage().widthProperty() != null
            && app.stage().heightProperty() != null) {
            app.stage().widthProperty().addListener(stageWidthListener);
            app.stage().heightProperty().addListener(stageHeightListener);
            stageHeightListener = null;
            stageWidthListener = null;
        }
    }

    /**
     * logs the player out, when the logout button is pressed.
     */
    @FXML
    public void handleLogoutButton() {
        //will be done in future UserManagementService
        JavaFxUtil.disableFor(logoutButton, Duration.seconds(5));
        Disposable dis = authService.logout().observeOn(fx_Scheduler).subscribe(response -> {
            Disposable dis2 = userService.setStatus(tokenProvider.getCurrentUser(), "offline")
                .observeOn(fx_Scheduler)
                .subscribe(response2 -> app.show("/login/login"), error2 -> {
                    Dialog.error(error2, "set Offline failed");
                    app.show("/login/login");
                });
            disposables.subscribe(dis2);
        }, error -> Dialog.error(error, "logout failed"));
        disposables.subscribe(dis);
    }

    /**
     * gets the players friends from the server, sorts and puts them in the local friendlist
     * variable
     */
    @OnRender
    public void getFriends() {
        disposables.subscribe(
            friendsService.getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(fx_Scheduler).subscribe(friendList::addAll,
                    error -> Dialog.error(error, "loading friends failed")));
    }

    /**
     * updates the local variable friendlist.
     */
    @OnRender(2)
    public void connectFriendToWS() {
        disposables.subscribe(
            subscribeEvent(
                this.webSocketBus.friendEvents(friendEvent -> friendEvent.data() != null),
                evt -> friendList.add(evt.data()),
                evt -> {
                    for (int i = 0; i < friendList.size(); i++) {
                        if (evt.data()._id().equals(friendList.get(i)._id())) {
                            friendList.set(i, evt.data());
                        }
                    }
                },
                evt -> friendList.removeIf(friend -> evt.data()._id().equals(friend._id())),
                error -> Dialog.error(error, "updating friends failed")
            )
        );
    }


    /**
     * filter after the substring in the searchField and updates with upcoming games
     */
    public void filterList(FilteredList<Game> filteredList) {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            String filter = newValue.toLowerCase();

            // Set the filteredList's predicate to name
            filteredList.setPredicate(game ->
                game.name().toLowerCase().contains(filter)
            );

            // Update labels using the original list and current filter
            boolean hasRunningGames = gamesList.stream()
                .filter(Game::started)
                .anyMatch(game -> game.name().toLowerCase().contains(filter));

            boolean hasOpenGames = gamesList.stream()
                .filter(game -> !game.started())
                .anyMatch(game -> game.name().toLowerCase().contains(filter));

            openLabel.setVisible(hasOpenGames);
            openLabel.setManaged(hasOpenGames);
            openGamesListView.setManaged(hasOpenGames);

            runningLabel.setVisible(hasRunningGames);
            runningLabel.setManaged(hasRunningGames);
            runningGamesListView.setManaged(hasRunningGames);

            if (hasRunningGames || hasOpenGames) {
                openGamesListView.setManaged(hasOpenGames);
                runningGamesListView.setManaged(hasRunningGames);
            } else {
                openGamesListView.setManaged(true);
                runningGamesListView.setManaged(true);
            }
        });
    }
}
