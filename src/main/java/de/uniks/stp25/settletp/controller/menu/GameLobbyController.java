package de.uniks.stp25.settletp.controller.menu;

import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyMapMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyMapSelectItemComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.controller.menu.components.SettingsComponent;
import de.uniks.stp25.settletp.controller.menu.components.SettingsSliderComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.GameSetting;
import de.uniks.stp25.settletp.model.GameSettings;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.controlsfx.control.Notifications;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers - Game Lobby")
@Controller
public class GameLobbyController extends SimpleController {

    public static final AppLogger log = AppLogger.of(GameLobbyController.class);

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public Provider<GameLobbyPlayerListComponent> playerListComponentProvider;
    @Inject
    public Provider<ChatComponent> chatComponentProvider;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public MapTemplatesService mapTemplatesService;
    @Inject
    public GameService gameService;
    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public SoundService soundService;
    @Inject
    public Provider<SettingsComponent> settingsComponentProvider;
    @Inject
    public Provider<GameLobbyMapMenuComponent> mapMenuComponentProvider;
    @Inject
    public Provider<GameLobbyMapSelectItemComponent> mapSelectItemComponentProvider;
    @Inject
    public MessageService messageService;

    @FXML
    public VBox settingsBox;
    @FXML
    private Button openSettingsButton;
    @FXML
    private Label gameNameLabel;
    @FXML
    private Button burgerMenuButton;
    @FXML
    private VBox playerContainer;
    @FXML
    Button startGameButton;
    @FXML
    Label readyErrorLabel;
    @FXML
    private Button leaveButton;
    @FXML
    private Button readyButton;
    @FXML
    private ColorPicker colorPicker;
    @FXML
    public Button chooseMapButton;
    @FXML
    public HBox mapContainer;

    @FXML
    private VBox chatContainer;
    @FXML
    private HBox mainContentHBox;
    @FXML
    private StackPane overlayPane;
    @FXML
    private ImageView roll7CheckboxIcon;
    @Param("playerList")
    public ObservableList<Member> playerList = FXCollections.observableArrayList();

    @Param("game")
    public Game game;
    /**
     * Cache that keeps the {@link #game} instance in sync with server-side changes.
     */
    public GameCache gameCache;
    public Member ownMember;
    public MapTemplateCache mapTemplateCache;

    private final Map<GameSetting, SettingsSliderComponent> settingsController = Map.of(
        GameSetting.MAP_RADIUS, new SettingsSliderComponent(), GameSetting.VICTORY_POINTS,
        new SettingsSliderComponent(), GameSetting.STARTING_RESOURCES,
        new SettingsSliderComponent());

    private GameSettings gameSettings = new GameSettings(2, 10, null, true, 0);

    // Regular expression pattern for valid CSS hex color code
    private static final String HEX_COLOR_REGEX = "^#([0-9a-fA-F]{6})$";
    // Map selection message constants
    private static final String MAP_SELECTION_MESSAGE_PREFIX = "##MAPSELECTION##";

    // Flag to track if the current user is voluntarily leaving
    private boolean isVoluntaryLeaving = false;

    public Boolean isHost() {
        return game.owner().equals(tokenProvider.getCurrentUser()._id());
    }

    /**
     * Set color of own user and call update
     *
     * @param color as CSS hex-color-string like "#DEAD07"
     */
    public void setColor(String color) {
        // handle server null value
        if (color != null && color.equals("null")) {
            this.color = "null";
            // check if valid CSS hex color string
        } else if (color != null && color.matches(HEX_COLOR_REGEX)) {
            this.color = color;
            // if null else just set to null
        } else if (color == null) {
            this.color = "null";
        }
        // else ignore value and just update screen
        update_user_color();

        // For hosts, ensure their ready status is properly reflected when they select a color
        if (isHost() && this.color != null && !this.color.equals("null")) {
            // Host should be ready when they have a valid color
            updateHostReadyStatus();
        }
    }

    // set color to string null, so server doesn't set color to #0000FF
    private String color = "null";

    @Inject
    public GameLobbyController() {
    }

    @OnInit
    public void initMapTemplateCache() {
        this.mapTemplateCache = new MapTemplateCache(mapTemplatesService, subscriber,
            webSocketBus.mapTemplateEvents(mapTemplateEvent -> true));

    }

    @OnRender
    public void render() {
        SettingsComponent.getSettingsPopup(app, openSettingsButton,
            settingsComponentProvider, false);

        /*
         * ColorPicker customisation -------------------------------------------------------
         * Remove the default “Custom Color …” hyperlink from the ColorPicker popup so that
         * users can **only** choose from the predefined palette.  We hide the node right
         * after the popup becomes visible.
         */
        if (colorPicker != null) {

            colorPicker.showingProperty().addListener((obs, wasShowing, isShowing) -> {
                if (isShowing) {
                    javafx.application.Platform.runLater(() -> {
                        for (javafx.stage.Window window : javafx.stage.Window.getWindows()) {
                            if (window instanceof javafx.stage.PopupWindow popup) {
                                if (popup.getScene() != null && popup.getScene().getRoot() != null
                                    && popup.getScene().getRoot().lookup(".color-palette")
                                    != null) {

                                    popup.getScene().getRoot().lookupAll(".hyperlink")
                                        .forEach(node -> {
                                            if (node instanceof javafx.scene.control.Hyperlink hl) {
                                                hl.setOpacity(0);
                                                hl.setFocusTraversable(false);
                                                hl.setOnAction(Event::consume);
                                            }
                                        });
                                }
                            }
                        }
                    });
                }
            });
        }
    }

    @OnRender
    public void renderGameSettings() {
        final Supplier<Boolean> isHost = this::isHost;
        final Supplier<Boolean> isMapRadiusLocked = this::areMapsOutForVoting;

        // Initialize controls with current settings
        updateRoll7Checkbox(gameSettings.roll7());

        // Set up event handlers for the new controls
        setupNewSettingsControls();

        // Add starting resources slider
        this.settingsBox.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.STARTING_RESOURCES),
                Map.of("setting", GameSetting.STARTING_RESOURCES, "setValue",
                    (Consumer<Integer>) v -> {
                        this.gameSettings = new GameSettings(gameSettings.mapRadius(),
                            gameSettings.victoryPoints(), null, gameSettings.roll7(), v);
                        updateGameSettings();
                    }, "isHost", isHost)));

        this.settingsBox.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.VICTORY_POINTS),
                Map.of("setting", GameSetting.VICTORY_POINTS, "setValue", (Consumer<Integer>) v -> {
                    this.gameSettings = new GameSettings(gameSettings.mapRadius(), v, null,
                        gameSettings.roll7(), gameSettings.startingResources());
                    updateGameSettings();
                }, "isHost", isHost)));
        this.settingsBox.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.MAP_RADIUS),
                Map.of("setting", GameSetting.MAP_RADIUS, "setValue", (Consumer<Integer>) v -> {
                    this.gameSettings = new GameSettings(v, gameSettings.victoryPoints(), null,
                        gameSettings.roll7(), gameSettings.startingResources());
                    updateGameSettings();
                }, "isHost", isHost, "isLocked", isMapRadiusLocked)));
    }

    private void updateGameSettings() {
        subscriber.subscribe(
            this.gameService.updateGame(game._id(), null, null, null, false, gameSettings));
        BoardGeometryService.BOARD_RADIUS = gameSettings.mapRadius();
    }

    private void updateGameSettings(GameSettings newSettings) {
        if (newSettings != null) {
            gameSettings = newSettings;
            settingsController.get(GameSetting.MAP_RADIUS).setSliderValue(newSettings.mapRadius());
            settingsController.get(GameSetting.VICTORY_POINTS)
                .setSliderValue(newSettings.victoryPoints());
            settingsController.get(GameSetting.STARTING_RESOURCES)
                .setSliderValue(newSettings.startingResources());

            // Update the Roll7 checkbox
            updateRoll7Checkbox(newSettings.roll7());

            // Update control states when settings change (for host changes)
            updateControlStates();
        }
    }

    @OnInit
    public void initServerCommunication() {
        // REST an initial load
        // of members (synchronous on FX thread for immediate rendering)
        // Initial load of members (synchronous on FX thread for immediate rendering)
        // initialize game cache via WebSocketBus-based event stream
        gameCache = new GameCache(game, disposables, webSocketBus,
            webSocketBus.gameEvents(gameEvent -> gameEvent.event().contains(game._id())));
        disposables.subscribe(gameMembersService.getGameMembers(game._id()).subscribe(list -> {
            // Add initial members without duplicating existing entries
            for (Member m : list) {
                if (!playerList.contains(m)) {
                    playerList.add(m);
                }
            }
            // Initialize ownMember to the current user
            this.ownMember = list.stream()
                .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id())).findFirst()
                .orElse(null);
        }, throwable -> ErrorHandler.create().handle(throwable)));
        disposables.subscribe(subscribeEvent(this.webSocketBus.memberEvents(
            memberEvent -> memberEvent.event().contains(this.game._id())), addEvt -> {
            if (!playerList.contains(addEvt.data())) {
                playerList.add(addEvt.data());
                soundService.playSoundEffect(SoundEnum.LOBBY_JOIN_SOUND);
            }
        }, updateEvt -> {
            for (int i = 0; i < playerList.size(); i++) {
                if (playerList.get(i).userId().equals(updateEvt.data().userId())) {
                    playerList.set(i, updateEvt.data());
                    break;
                }
            }
        }, removeEvt -> {
            playerList.removeIf(x -> x.userId().equals(removeEvt.data().userId()));
            // If the current player was removed (kicked / left), leave a lobby
            if (removeEvt.data().userId().equals(tokenProvider.getCurrentUser()._id())) {
                // Only show kick notification if this wasn't a voluntary leave
                if (!isVoluntaryLeaving) {
                    Label icon = new Label("ℹ️"); // Unicode info symbol
                    icon.setStyle("-fx-font-size: 18;");
                    Notifications.create().title("You got kicked")
                        .owner(overlayPane.getScene().getWindow()).hideAfter(Duration.seconds(5))
                        .text("The owner of the game: " + this.game.name() + " : kicked you")
                        .position(Pos.BOTTOM_RIGHT).graphic(icon).show();
                }
                app.show("/mainMenu/mainLobby");
            }
            soundService.playSoundEffect(SoundEnum.LOBBY_JOIN_SOUND);
        }, error -> {
            log.error("GameLobby", "GameLobbyController.manageMemberList: WebSocket error: {}",
                error);
            ErrorHandler.create().handle(error);
        }));

        playerList.addListener((ListChangeListener<Member>) change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasUpdated()) {
                    // Update ownMember reference if it was updated
                    if (change.wasUpdated()) {
                        for (Member updatedMember : change.getList()) {
                            if (updatedMember.userId()
                                .equals(tokenProvider.getCurrentUser()._id())) {
                                this.ownMember = updatedMember;
                                break;
                            }
                        }
                    }
                    renderPlayerInfos(); // Ensure the button is updated if ownMember just arrived
                }
            }
        });

        // subscribe to started field of game
        disposables.subscribe(
            webSocketBus.gameEvents(evt -> evt.event().equals("games." + game._id() + ".updated"))
                .observeOn(fx_Scheduler).subscribe(evt -> {
                    GameSettings newSettings = evt.data().settings();
                    if (newSettings != null && (newSettings.mapRadius() != gameSettings.mapRadius()
                        || newSettings.victoryPoints() != gameSettings.victoryPoints()
                        || newSettings.roll7() != gameSettings.roll7()
                        || newSettings.startingResources() != gameSettings.startingResources())) {
                        // Only unready non-host players when settings change
                        if (!tokenProvider.getCurrentUser()._id().equals(gameCache.get().owner())) {
                            toggleReady(false,
                                true); // Suppress color error when auto-un-readying due to settings change
                        }
                    }
                    updateGameSettings(newSettings);
                    if (evt.data().started()) {
                        log.info("GameLobby", "Game has started: {}", evt.data());
                        app.show("/login/mainMenu/mainLobby/gameLobby/inGame",
                            Map.of("game", evt.data()));
                    }
                }, throwable -> {
                    log.error("GameLobby", "Error subscribing to game started events", throwable);
                    ErrorHandler.create().handle(throwable);
                }));

        // Subscribe to map selection messages
        subscribeToMapSelectionMessages();
    }

    @OnRender(1)
    public void renderPlayerInfos() {
        // Guard: ensure ownMember is initialized before proceeding
        if (ownMember == null) {
            // Attempt to initialize ownMember if not yet set
            this.ownMember = playerList.stream()
                .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id())).findFirst()
                .orElse(null);
            // Skip rendering until ownMember is available
            if (ownMember == null) {
                return;
            }
            /*
             * If the user has already picked a color **before** the initial members were fetched
             * (e.g. because the REST response was delayed) the previous setColor() call could not
             * propagate the choice to the server as {@link #ownMember} was still {@code null} at
             * that point.  Now that the member record is finally available we retry the update so
             * the color information is synchronised properly.  The method internally checks for
             * {@code ownMember == null} and the validity of {@link #color}, therefore calling it
             * here is safe and idempotent.
             */
            update_user_color();
        }
        // react to host changes: update host icon, kick and ready button visibility
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String newHostId = newVal.owner();
                // Show ready button only if current user is not host
                boolean isHost = tokenProvider.getCurrentUser()._id().equals(newHostId);
                readyButton.setVisible(!isHost);
            }
        });
        // Determine host and self-for ready behavior
        String hostId = gameCache.get().owner();
        boolean isHostItem = ownMember.userId().equals(hostId);
        boolean isCurrentUser = tokenProvider.getCurrentUser()._id().equals(ownMember.userId());
        // Host is always ready and cannot toggle; only non-host current user may toggle
        if (readyButton != null) {
            readyButton.setVisible(isCurrentUser && !isHostItem);
        }
        boolean readyState = isHostItem || ownMember.ready();
        updateReadyStyle(readyState);
    }

    @OnRender
    public void manageMemberList() {
        // -----------------------------------------
        // Keep the current game instance up-to-date
        // -----------------------------------------
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                this.game = newVal;
                // Update UI (e.g., name label) on FX thread
                gameNameLabel.setText(newVal.name());

                // Update control states when host changes
                updateControlStates();

                // Ensure that a user who becomes the new host is always ready.
                // If the owner of the game changed to the current user and this user is currently
                // marked as not ready, update the ready status via the REST service.
                String currentUserId = tokenProvider.getCurrentUser()._id();
                if (newVal.owner().equals(currentUserId)) {
                    // find the member representation of the current user
                    playerList.stream().filter(m -> m.userId().equals(currentUserId)).findFirst()
                        .filter(m -> !m.ready()).ifPresent(m -> {
                            // only send, if there is a valid color set
                            String usedColor =
                                (this.color != null && !this.color.equals("null")) ? this.color
                                    : m.color();
                            if (usedColor == null || usedColor.isBlank()) {
                                log.warn("GameLobbyController", "Invalid color value");
                                return;
                            }
                            disposables.subscribe(
                                gameMembersService.updateGameMember(newVal._id(), currentUserId,
                                        new UpdateMemberDto(true, usedColor, null))
                                    .subscribe(updated -> {/* noop */},
                                        ErrorHandler.create()::handle));
                        });
                }

                updateStartButton();
            } else {
                // Game was deleted – leave a lobby gracefully
                app.show("/mainMenu/mainLobby");
            }
        });
        gameNameLabel.setText(game.name());

        // Update the start button on any change to player list
        playerList.addListener((ListChangeListener<Member>) change -> updateStartButton());
        // Clear before loading (keep any pre-seeded items but avoid duplicates)
        //playerList.clear();
        // Initial button state
        updateStartButton();

        // render chat box and player list
        renderSubComponents();

        // Reconstruct map voting state from existing messages
        reconstructMapVotingState();
    }

    @OnDestroy
    public void onDestroy() {
        // dispose from events
        super.dispose();
    }

    /**
     * Handles the Start Game button click.
     */
    @FXML
    public void handleStartGameButton() {
        // Only host may start
        String currentUser = tokenProvider.getCurrentUser()._id();
        String hostId = gameCache.get().owner();
        boolean isHost = currentUser.equals(hostId);
        // Check if all players ready (treat host as always ready)
        boolean allReady = playerList.stream()
            .allMatch(m -> m.ready() || m.userId().equals(hostId));
        boolean allColor = playerList.stream()
            .allMatch(m -> (m.color() != null && !m.color().equals("null")));
        if (isHost) {
            if (!allReady) {
                readyErrorLabel.setText("Cannot start until all players are ready.");
                readyErrorLabel.setVisible(true);
            } else if (!allColor) {
                readyErrorLabel.setText("Cannot start until all players have chosen their color.");
                readyErrorLabel.setVisible(true);
//            } else if (playerList.size() < 2 && !Constants.DEV_MODE) {
//                readyErrorLabel.setText("Cannot start with less than 2 players.");
//                readyErrorLabel.setVisible(true);
            } else {
                // Find the map with the highest vote count
                String selectedMapId = getHighestVotedMapId();

                // Update game settings with the selected map
                GameSettings updatedSettings = new GameSettings(
                    gameSettings.mapRadius(),
                    gameSettings.victoryPoints(),
                    selectedMapId,
                    gameSettings.roll7(),
                    gameSettings.startingResources()
                );

                // proceed to in-game view immediately for responsive UI, update the game state
                // asynchronously in the background. The unit tests assert the navigation only.

                subscriber.subscribe(
                    gameService.updateGame(game._id(), null, null, null, true, updatedSettings)
                        .observeOn(fx_Scheduler).subscribe(
                            g -> log.info("GameLobby", "Game started (flag saved) for {} with map {}",
                                g._id(), selectedMapId),
                            err -> log.warn("GameLobby", "Could not set started flag: {}", err)));
            }
        }
    }

    /**
     * Determines the map ID with the highest vote count. In case of a tie, randomly selects one of
     * the tied maps.
     *
     * @return the ID of the selected map, or null if no maps are available for voting
     */
    private String getHighestVotedMapId() {
        java.util.List<GameLobbyMapSelectItemComponent> mapComponents = new java.util.ArrayList<>();

        // Collect all map select item components from the mapContainer
        for (javafx.scene.Node child : mapContainer.getChildren()) {
            if (child instanceof GameLobbyMapSelectItemComponent mapComponent) {
                mapComponents.add(mapComponent);
            }
        }

        if (mapComponents.isEmpty()) {
            log.warn("GameLobby",
                "No map voting components found, cannot determine highest voted map");
            return null;
        }

        // Find the highest vote count
        int maxVotes = mapComponents.stream()
            .mapToInt(GameLobbyMapSelectItemComponent::getTotalVotes)
            .max()
            .orElse(0);

        // Get all maps with the maximum vote count
        java.util.List<GameLobbyMapSelectItemComponent> tiedMaps = mapComponents.stream()
            .filter(component -> component.getTotalVotes() == maxVotes)
            .toList();

        // Randomly select one from the tied maps
        java.util.Random random = new java.util.Random();
        GameLobbyMapSelectItemComponent selectedComponent = tiedMaps.get(
            random.nextInt(tiedMaps.size()));

        String selectedMapId = selectedComponent.getMapTemplate()._id();
        log.info("GameLobby", "Selected map {} with {} votes (from {} tied maps)",
            selectedComponent.getMapTemplate().name(), maxVotes, tiedMaps.size());

        return selectedMapId;
    }

    /**
     * Handles the burger menu button click.
     */
    @FXML
    public void handleLeaveButton() {
        // Set flag to indicate voluntary leaving to prevent kick notification
        isVoluntaryLeaving = true;

        JavaFxUtil.disableFor(leaveButton, Duration.seconds(5));
        String currentUser = tokenProvider.getCurrentUser()._id();
        String gameId = gameCache.get()._id();
        boolean isHost = currentUser.equals(gameCache.get().owner());

        if (isHost) {
            if (playerList.size() <= 1) {
                // Host is alone -> delete game
                disposables.subscribe(
                    gameService.deleteGame(gameId).observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(g -> app.show("/mainMenu/mainLobby"),
                            ErrorHandler.create()::handle));
            } else {
                // Hand over host role to next member and leave
                String newOwnerId = playerList.stream().map(Member::userId)
                    .filter(id -> !id.equals(currentUser)).findFirst().orElse(null);

                if (newOwnerId == null) {
                    // Fallback: should not happen but prevent NPE
                    app.show("/mainMenu/mainLobby");
                    return;
                }

                // Navigate away immediately; execute ownership handover and leave request in the
                // background.  Tests verify both repository calls, therefore we still perform the
                // requests, but the UI transition no longer waits for their completion.

                app.show("/mainMenu/mainLobby");

                disposables.subscribe(
                    gameService.updateGame(gameId, null, newOwnerId, null, game.started(), null)
                        .flatMap(g -> gameMembersService.deleteGameMember(gameId, currentUser))
                        .subscribe(x -> log.info("GameLobby", "Host left – ownership transferred"),
                            ErrorHandler.create()::handle));
            }
        } else {
            // Normal player leaves via members delete
            disposables.subscribe(gameMembersService.deleteGameMember(gameId, currentUser)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(m -> app.show("/mainMenu/mainLobby"), ErrorHandler.create()::handle));
        }
    }


    /**
     * handles color picker
     */
    @FXML
    private void handleColorPicker() {
        // get color as CSS hex String
        Color color = colorPicker.getValue();
        this.setColor(String.format("#%02X%02X%02X", (int) Math.round(color.getRed() * 255),
            (int) Math.round(color.getGreen() * 255), (int) Math.round(color.getBlue() * 255)));
    }

    /**
     * send color update to server
     */
    void update_user_color() {
        if (ownMember != null) {
            // get ready-state of ownMember
            boolean isReady = ownMember.ready();

            if (this.color != null && !this.color.equals("null")) {
                // rest call to update player color
                UpdateMemberDto update = new UpdateMemberDto(isReady, this.color, null);
                disposables.subscribe(
                    gameMembersService.updateGameMember(ownMember.gameId(), ownMember.userId(),
                        update).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(m -> {/* noop */},
                        err -> log.error("GameLobby", "Error updating member color", err)));
            }
        }
    }

    /**
     * Renders the chat and player list once the UserCache is ready.
     */
    private void renderSubComponents() {
        double spacing = mainContentHBox.getSpacing();
        chatContainer.prefWidthProperty()
            .bind(mainContentHBox.widthProperty().subtract(spacing).divide(2));
        playerContainer.prefWidthProperty()
            .bind(mainContentHBox.widthProperty().subtract(spacing).divide(2));

        // Add a chat component to left side and let it grow to fill
        var chatNode = app.initAndRender(chatComponentProvider.get(),
            Map.of("gameID", game._id(), "notifyForNewMessages", (Runnable) () -> {
            }));
        chatContainer.getChildren().add(chatNode);
        javafx.scene.layout.VBox.setVgrow(chatNode, javafx.scene.layout.Priority.ALWAYS);
        // Initialize and insert a player list component at top of right side
        // Pass necessary services and parameters to each player item
        var playerListNode = app.initAndRender(playerListComponentProvider.get(),
            Map.of("gameCache", gameCache, "playerList", playerList, "gameMembersService",
                gameMembersService, "subscriber", disposables, "tokenProvider", tokenProvider,
                "overlayPane", overlayPane));
        playerContainer.getChildren().addFirst(playerListNode);
        javafx.scene.layout.VBox.setVgrow(playerListNode, javafx.scene.layout.Priority.ALWAYS);
    }

    /**
     * Enables the start button only if all players ready.
     */
    void updateStartButton() {
        // Treat host as always ready
        String hostId = gameCache.get().owner();
        boolean allReady = playerList.stream()
            .allMatch(m -> (m.ready() || m.userId().equals(hostId)));
        boolean allColor = playerList.stream()
            .allMatch(m -> (m.color() != null && !m.color().equals("null")));
        boolean isHost = tokenProvider.getCurrentUser()._id().equals(gameCache.get().owner());
        // Host button visible and enabled only if host and everyone ready
        startGameButton.setVisible(isHost);
        chooseMapButton.setVisible(isHost);
        if (isHost) {
            // Always enable the button; show red background if not all players ready
            startGameButton.setDisable(false);
            if (allReady && allColor) {
                startGameButton.setStyle("-fx-text-fill: green");
            } else {
                startGameButton.setStyle("-fx-text-fill: #E94C4C;");
            }
        }
        // hide the error label on any state change
        readyErrorLabel.setVisible(false);
    }

    /**
     * Adds functionality to the top right burger menu button.
     */
    @OnRender(1)
    public void prepareBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent,
            Map.of("parent", overlayPane, "button", burgerMenuButton));
        burgerMenuComponent.prepare();
    }

    /**
     * Toggles ready state when the ready button is clicked.
     */
    @FXML
    public void onReadyClicked() {
        boolean newReady = !ownMember.ready();
        // only send update if color is set correctly, because player can only be ready if color is set to
        toggleReady(newReady);
    }

    private void toggleReady(boolean newReady) {
        toggleReady(newReady, false);
    }

    private void toggleReady(boolean newReady, boolean suppressColorError) {
        // Check if current user is host - host should never be toggled to unready
        boolean isCurrentHost = tokenProvider.getCurrentUser()._id()
            .equals(gameCache.get().owner());

        if (isCurrentHost && !newReady) {
            // Host should never be set to unready, ignore this call
            return;
        }

        if (this.color != null && !this.color.equals("null")) {
            subscriber.subscribe(
                gameMembersService.updateGameMember(gameCache.get()._id(), ownMember.userId(),
                        new UpdateMemberDto(newReady, this.color, null))
                    .observeOn(FulibFxApp.FX_SCHEDULER).subscribe(m -> {
                        // Reflect change in shared playerList so models stay in sync
                        if (playerList != null) {
                            for (int i = 0; i < playerList.size(); i++) {
                                if (playerList.get(i).userId().equals(m.userId())) {
                                    playerList.set(i, m);
                                    break;
                                }
                            }
                        }
                        // Update ownMember reference to reflect the new state
                        this.ownMember = m;
                    }, err -> log.error("GameLobby", "Error updating ready state for {}",
                        ownMember.userId(), err)));
        }
        // Optimistically update the UI based on the toggled state (only for non-host)
        if (!isCurrentHost) {
            updateReadyStyle(newReady, suppressColorError);
        }
    }

    /**
     * Updates the text color based on ready status.
     */
    void updateReadyStyle(boolean ready) {
        updateReadyStyle(ready, false);
    }

    /**
     * Updates the text color based on ready status.
     *
     * @param ready              The ready state
     * @param suppressColorError Whether to suppress showing the color error message
     */
    void updateReadyStyle(boolean ready, boolean suppressColorError) {
        // Check if current user is host - host is always ready and should never show color errors
        boolean isCurrentHost = tokenProvider.getCurrentUser()._id()
            .equals(gameCache.get().owner());

        if (isCurrentHost) {
            // Host is always ready, never show error messages
            if (readyErrorLabel != null) {
                readyErrorLabel.setVisible(false);
            }
            return; // Exit early for host - no need to update ready button style
        }

        // For non-host players, check color requirements
        boolean readyColor = true;
        if (this.color == null || this.color.equals("null")) {
            ready = false;
            readyColor = false;
            // Only show the color error message if not suppressed
            if (readyErrorLabel != null && !suppressColorError) {
                this.readyErrorLabel.setVisible(true);
                this.readyErrorLabel.setText("You need to choose a color!");
            } else if (readyErrorLabel != null) {
                this.readyErrorLabel.setVisible(false);
            }
        } else {
            if (readyErrorLabel != null) {
                this.readyErrorLabel.setVisible(false);
            }
        }

        // Update text and color immediately (only for non-host)
        if (readyButton != null) {
            readyButton.setText(ready ? "Unready" : "Ready");
            if (!readyColor) {
                readyButton.setStyle("-fx-text-fill: lightgray;");
                readyButton.setOpacity(0.5);
            } else if (ready) {
                readyButton.setStyle("-fx-text-fill: green;");
                readyButton.setOpacity(1);
            } else {
                readyButton.setStyle("-fx-text-fill: #E94C4C");
                readyButton.setOpacity(1);
            }
        }
    }

    /**
     * Handles the Choose Map button click.
     */
    @FXML
    public void handleChooseMapButton() {
        if (!isHost()) {
            return; // Only host can choose map
        }

        // Create the map menu component
        GameLobbyMapMenuComponent mapMenuComponent = mapMenuComponentProvider.get();

        // Initialize the component with necessary parameters
        app.initAndRender(mapMenuComponent,
            Map.of("overlayPane", overlayPane, "subscriber", subscriber, "gameCache", gameCache,
                "mapTemplateCache", mapTemplateCache, "mapTemplateList",
                mapTemplateCache.templates));

        // Create a semi-transparent background
        StackPane backgroundPane = new StackPane();
        backgroundPane.setStyle("-fx-background-color: rgba(0, 0, 0, 0.5);");
        backgroundPane.setOnMouseClicked(event -> {
            // Close overlay when clicking on background
            overlayPane.getChildren().remove(backgroundPane);
        });

        // Size the map menu to 85% of the screen
        mapMenuComponent.prefWidthProperty().bind(overlayPane.widthProperty().multiply(0.85));
        mapMenuComponent.prefHeightProperty().bind(overlayPane.heightProperty().multiply(0.85));
        mapMenuComponent.setMaxWidth(Region.USE_PREF_SIZE);
        mapMenuComponent.setMaxHeight(Region.USE_PREF_SIZE);

        // Prevent clicks on the map menu from closing the overlay
        // Stop the event from bubbling up to the background
        mapMenuComponent.setOnMouseClicked(Event::consume);

        // Center the component in the overlay
        StackPane.setAlignment(mapMenuComponent, Pos.CENTER);

        // Add both background and component to overlay
        backgroundPane.getChildren().add(mapMenuComponent);
        overlayPane.getChildren().add(backgroundPane);

        // Set the callback for the confirm button in the map menu
        mapMenuComponent.setOnConfirmCallback(() -> {
            handleConfirmMapSelection(mapMenuComponent.getSelectedMaps());
            overlayPane.getChildren().remove(backgroundPane);
        });

        log.info("GameLobby", "Map selection menu opened");
    }

    /**
     * Handles the confirmation of map selection from the map menu. Sends the selection to all lobby
     * members and populates the local mapContainer.
     */
    private void handleConfirmMapSelection(List<MapTemplate> selectedMaps) {
        // Send map selection message to all lobby members
        sendMapSelectionMessage(selectedMaps);

        // Populate the local map container
        populateMapContainer(selectedMaps);

        log.info("GameLobby", "Map selection completed and sent to all members");
    }

    /**
     * Sends a map selection message to all lobby members.
     */
    private void sendMapSelectionMessage(List<MapTemplate> selectedMaps) {
        String gameId = gameCache.get()._id();
        StringBuilder mapIds = new StringBuilder();

        for (int i = 0; i < selectedMaps.size(); i++) {
            mapIds.append(selectedMaps.get(i)._id());
            if (i < selectedMaps.size() - 1) {
                mapIds.append(",");
            }
        }

        String message = String.format("%s|%s", MAP_SELECTION_MESSAGE_PREFIX, mapIds);

        subscriber.subscribe(
            messageService.createMessage("games", gameId, message)
                .subscribe(
                    sent -> log.debug("MapSelection", "Map selection message sent successfully"),
                    err -> log.error("MapSelection", "Error sending map selection message: {}", err)
                )
        );
    }

    /**
     * Subscribes to map selection messages from the WebSocket.
     */
    private void subscribeToMapSelectionMessages() {
        subscriber.subscribe(
            webSocketBus.gameMessageEvents(event -> event.event().contains(gameCache.get()._id()))
                .filter(event -> event.data().body().startsWith(MAP_SELECTION_MESSAGE_PREFIX))
                .subscribe(
                    this::handleMapSelectionMessage,
                    err -> log.error("MapSelection", "Error handling map selection message: {}",
                        err)
                )
        );
    }

    /**
     * Handles incoming map selection messages.
     */
    private void handleMapSelectionMessage(
        de.uniks.stp25.settletp.model.network.Event<de.uniks.stp25.settletp.model.Message> event) {
        try {
            String messageBody = event.data().body();
            String[] parts = messageBody.split("\\|");
            if (parts.length < 2 && parts[0].equals(MAP_SELECTION_MESSAGE_PREFIX)) {
                log.info("MapSelection", "Received empty map selection message: {}", messageBody);
                javafx.application.Platform.runLater(() -> populateMapContainer(null));
                return; // Invalid message format
            }
            if (parts.length == 2 && parts[0].equals(MAP_SELECTION_MESSAGE_PREFIX)) {
                String mapIdsString = parts[1];
                String[] mapIds = mapIdsString.split(",");

                // Find the corresponding MapTemplate objects from the cache
                List<MapTemplate> selectedMaps = new java.util.ArrayList<>();
                for (String mapId : mapIds) {
                    mapTemplateCache.templates.stream()
                        .filter(template -> template._id().equals(mapId.trim()))
                        .findFirst()
                        .ifPresent(selectedMaps::add);
                }

                // Update UI on FX thread
                javafx.application.Platform.runLater(() -> populateMapContainer(selectedMaps));

                log.debug("MapSelection", "Processed map selection message with {} maps",
                    selectedMaps.size());
            }
        } catch (Exception e) {
            log.error("MapSelection", "Error parsing map selection message: {}", e.getMessage());
        }
    }

    /**
     * Populates the mapContainer with GameLobbyMapSelectItemComponents for the given maps. This
     * method is called both locally (by host) and remotely (by message handler).
     */
    private void populateMapContainer(List<MapTemplate> selectedMaps) {
        // Clear the current map container
        mapContainer.getChildren().clear();

        if (selectedMaps == null) {
            log.info("GameLobby", "No maps selected, clearing mapContainer");
            // If no maps are selected, just return
            return;
        }

        log.info("GameLobby", "Populating mapContainer with {} selected maps", selectedMaps.size());

        // Add an initial spacer region for proper spacing
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        mapContainer.getChildren().add(spacer);

        // Add each selected map as a GameLobbyMapSelectItemComponent
        for (MapTemplate mapTemplate : selectedMaps) {
            GameLobbyMapSelectItemComponent mapSelectItem = mapSelectItemComponentProvider.get();

            // Initialize the component with necessary parameters
            app.initAndRender(mapSelectItem, Map.of(
                "overlayPane", overlayPane,
                "subscriber", subscriber,
                "gameCache", gameCache,
                "mapTemplate", mapTemplate
            ));

            // Add to the container
            mapContainer.getChildren().add(mapSelectItem);

            // Add more spacer regions for proper spacing
            Region s = new Region();
            HBox.setHgrow(s, javafx.scene.layout.Priority.ALWAYS);
            mapContainer.getChildren().add(s);

            log.info("GameLobby", "Added map to container: {}", mapTemplate.name());
        }

        // Update control states after map container changes
        // This will lock/unlock the map radius slider based on whether maps are out for voting
        updateControlStates();
    }

    /**
     * Handles the roll7 checkbox click event.
     */
    @FXML
    public void handleRoll7Checkbox() {
        if (!isHost()) {
            return; // Only host can change settings
        }

        boolean newRoll7 = !gameSettings.roll7();
        this.gameSettings = new GameSettings(gameSettings.mapRadius(), gameSettings.victoryPoints(),
            null, newRoll7, gameSettings.startingResources());
        updateRoll7Checkbox(newRoll7);
        updateGameSettings();
    }

    /**
     * Sets up event handlers for the new settings controls.
     */
    private void setupNewSettingsControls() {
        if (roll7CheckboxIcon != null) {
            // Icon is already clickable via FXML onMouseClicked
            roll7CheckboxIcon.setDisable(!isHost());
        }
    }

    /**
     * Updates the visual state of the roll7 checkbox.
     */
    private void updateRoll7Checkbox(boolean checked) {
        if (roll7CheckboxIcon != null) {
            roll7CheckboxIcon.setImage(new javafx.scene.image.Image(
                Objects.requireNonNull(
                    getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/" +
                        (checked ? "checkbox-checked.png" : "checkbox-unchecked.png")))));
        }
    }

    /**
     * Updates the state of all settings controls based on whether the current user is the host.
     */
    private void updateControlStates() {
        boolean isCurrentHost = isHost();

        // Update the Roll7 checkbox state
        if (roll7CheckboxIcon != null) {
            roll7CheckboxIcon.setDisable(!isCurrentHost);
        }

        // Update all settings slider components disabled state
        for (SettingsSliderComponent sliderComponent : settingsController.values()) {
            if (sliderComponent != null) {
                sliderComponent.updateDisabledState();
            }
        }

        // Update other host-specific controls
        if (chooseMapButton != null) {
            chooseMapButton.setVisible(isCurrentHost);
        }

        if (startGameButton != null) {
            startGameButton.setVisible(isCurrentHost);
        }
    }

    /**
     * Updates the host's ready status to the server when they select a color.
     */
    private void updateHostReadyStatus() {
        if (ownMember != null && this.color != null && !this.color.equals("null")) {
            subscriber.subscribe(
                gameMembersService.updateGameMember(ownMember.gameId(), ownMember.userId(),
                        new UpdateMemberDto(true, this.color, null))
                    .observeOn(FulibFxApp.FX_SCHEDULER).subscribe(m -> {
                        // Update the local playerList so the UI reflects the change
                        if (playerList != null) {
                            for (int i = 0; i < playerList.size(); i++) {
                                if (playerList.get(i).userId().equals(m.userId())) {
                                    playerList.set(i, m);
                                    break;
                                }
                            }
                        }
                        // Update ownMember reference
                        this.ownMember = m;
                    }, err -> log.error("GameLobby", "Error updating host ready status", err)));
        }
    }

    /**
     * Determines if maps are currently out for voting.
     *
     * @return true if there are maps available for voting, false otherwise
     */
    private boolean areMapsOutForVoting() {
        // Check if there are any map select item components in the mapContainer
        for (javafx.scene.Node child : mapContainer.getChildren()) {
            if (child instanceof GameLobbyMapSelectItemComponent) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reconstructs the map voting state by checking existing chat messages for map selection
     * information. This is called when a player joins a lobby that already has maps selected for
     * voting.
     */
    private void reconstructMapVotingState() {
        String gameId = gameCache.get()._id();

        // If cache is empty, wait a bit and try again
        if (mapTemplateCache.templates.isEmpty()) {
            log.debug("MapSelection", "MapTemplateCache is empty, waiting for it to load...");

            // Schedule reconstruction to run after a short delay to allow cache to load
            javafx.application.Platform.runLater(() -> {
                // Wait 500ms and try again
                new Thread(() -> {
                    try {
                        Thread.sleep(500);
                        javafx.application.Platform.runLater(this::reconstructMapVotingState);
                    } catch (InterruptedException e) {
                        log.warn("MapSelection", "Reconstruction retry interrupted");
                    }
                }).start();
            });
            return;
        }

        subscriber.subscribe(
            messageService.getMessages("games", gameId)
                .subscribe(messageList -> {
                    // Process each message in the list
                    for (de.uniks.stp25.settletp.model.Message message : messageList) {
                        if (message.body().startsWith(MAP_SELECTION_MESSAGE_PREFIX)) {
                            String body = message.body();
                            String[] parts = body.split("\\|");

                            if (parts.length == 2 && parts[0].equals(
                                MAP_SELECTION_MESSAGE_PREFIX)) {
                                String mapIdsString = parts[1];
                                String[] mapIds = mapIdsString.split(",");

                                // Find the corresponding MapTemplate objects from the cache
                                List<MapTemplate> selectedMaps = new java.util.ArrayList<>();
                                for (String mapId : mapIds) {
                                    String trimmedMapId = mapId.trim();

                                    mapTemplateCache.templates.stream()
                                        .filter(template -> template._id().equals(trimmedMapId))
                                        .findFirst()
                                        .ifPresent(selectedMaps::add);
                                }

                                // Update UI on FX thread
                                javafx.application.Platform.runLater(
                                    () -> populateMapContainer(selectedMaps));

                                log.debug("MapSelection",
                                    "Reconstructed map voting state with {} maps",
                                    selectedMaps.size());

                                // Break after processing the first (most recent) map selection message
                                break;
                            }
                        }
                    }
                }, err -> log.error("MapSelection", "Error reconstructing map voting state: {}",
                    err))
        );
    }
}
