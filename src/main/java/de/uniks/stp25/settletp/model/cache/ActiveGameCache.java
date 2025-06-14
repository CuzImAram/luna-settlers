package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javax.inject.Inject;
import javax.inject.Singleton;
import javafx.scene.image.Image;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.List;
import java.util.Arrays;
import java.util.HashMap;
import java.util.ArrayList;

import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;
import javafx.collections.ListChangeListener;

@Singleton
public class ActiveGameCache {

    private static final AppLogger logger = AppLogger.of(ActiveGameCache.class);

    // _______ Injects _____________
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    PioneersService pioneersService;
    @Inject
    UserService userService;
    @Inject
    Subscriber subscriber;
    @Inject
    TokenProvider tokenProvider;

    // _______ Fields ______________
    private String gameId = null;
    private final ObjectProperty<Player> ownPlayer = new SimpleObjectProperty<>();
    private final ObjectProperty<Integer> lastRoll = new SimpleObjectProperty<>(null);
    // Always keep non-null property references so listeners can be attached safely
    private final ObjectProperty<Map> map = new SimpleObjectProperty<>();
    private final ObjectProperty<State> state = new SimpleObjectProperty<>();
    private final ObjectProperty<Move> move = new SimpleObjectProperty<>();
    private final ObjectProperty<Player> currentPlayer = new SimpleObjectProperty<>(null);

    // Resource data fields
    private List<ResourceDetail> outpostResourcesCache;
    private List<ResourceDetail> hyperlaneResourcesCache;
    private List<ResourceDetail> starbaseResourcesCache;
    private java.util.Map<Image, Resources> imageToResourceTypeMapCache = new HashMap<>(); //2 MAPS USED INLINE IMPORT NEEDED

    // _______ ObservableLists _____
    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<ExpectedMove> expectedMove = FXCollections.observableArrayList();
    private final ObservableMap<String ,User> users = FXCollections.observableHashMap();


    @Inject
    public ActiveGameCache() {
    }

    /**
     * Active Game Cache setGameId upon setting the gameId the entire cache gets reinited
     *
     * @param gameId the Id as a string
     */
    public void setGameIDandInit(String gameId) {
        clean();
        this.gameId = gameId;
        init();
        setupCurrentPlayerUpdater();
        initializeResourceData();
    }

    /**
     * Initializes the cache by subscribing to player, map, and state updates
     * for the current game. Populates users and sets up WebSocket connections.
     */
    private void init() {
        this.subscriber.subscribe(
            this.pioneersService.getPlayers(this.gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    playerEvent -> {
                        this.players.setAll(playerEvent);
                        populateUsersFromPlayers();
                        updateCurrentPlayer();
                        logger.info("AGC", "Init player in active game cache");
                    }
                )
        );
        subscriber.subscribe(
            this.pioneersService.getMap(this.gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    mapEvt -> {
                        logger.info("AGC", "Init map in active game cache: {}",mapEvt);
                        this.map.set(mapEvt);
                    },
                    throwable -> logger.error(
                        "AGC",
                        "Error fetching map for game {}" + this.gameId,
                        throwable
                    )
                )
        );
        subscriber.subscribe(
            this.pioneersService.getState(this.gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    state -> {
                        logger.info("AGC", "Init state in active game cache: {}", state);
                        this.state.set(state);
                        this.expectedMove.clear();
                        if (state.expectedMoves() != null) {
                            this.expectedMove.addAll(state.expectedMoves());
                        }
                    },
                    throwable -> logger.error(
                        "AGC",
                        "Error fetching state for game {}" + this.gameId,
                        throwable
                    )
                )
        );
        for(Player p : this.players) {
            if(p.userId().equals(tokenProvider.getCurrentUser()._id())){
                this.ownPlayer.set(p);
                logger.info("AGC", "Own player set in active game cache: {}", p);
            }
        }
        setWebSocketConnection();
    }

    /**
     * Populates the users map with User objects for all players in the current game.
     */
    private void populateUsersFromPlayers() {
        this.subscriber.subscribe(
            this.userService.getUsers()
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    userEvent -> {
                        userEvent.stream().filter(u -> players.stream().anyMatch(p -> p.userId().equals(u._id()))).forEach(u -> this.users.put(u._id(), u));
                        logger.info("AGC", "Init Users in active game cache");
                    }
                )
        );
    }

    /**
     * Sets up WebSocket subscriptions for player, user, building, map, state, and move events
     * to keep the cache in sync with real-time updates.
     */
    private void setWebSocketConnection() {
        subscriber.subscribe(
            this.webSocketBus.playerEvents(
                    playerEvent -> playerEvent.data() != null
                        && playerEvent.data().gameId().equals(this.gameId)
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    playerEvent -> {
                        logger.info("AGC", "got playerEvent " + playerEvent.event());
                        if (playerEvent.event().endsWith("created")) {
                            Player p = playerEvent.data();
                            if (players.stream()
                                .noneMatch(existing -> existing.userId().equals(p.userId()))) {
                                players.add(p);
                                users.put(p.userId(), userService.getUserById(p.userId()).blockingFirst());
                                updateCurrentPlayer();
                            }
                        }
                        if (playerEvent.event().endsWith("updated")) {
                            Player p = playerEvent.data();
                            players.removeIf(existing -> existing.userId().equals(p.userId()));
                            players.add(p);
                            updateCurrentPlayer();
                        }
                        if (playerEvent.event().endsWith("deleted")) {
                            players.removeIf(
                                existing -> existing.userId().equals(playerEvent.data().userId()));
                            updateCurrentPlayer();
                        }
                    }
                )
        );

        subscriber.subscribe(
            this.webSocketBus.userEvents(
                userEvent -> userEvent.data() != null
                && players.stream().anyMatch(p -> p.userId().equals(userEvent.data()._id()))
            )
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                userEvent -> {
                    logger.info("AGC", "got userEvent " + userEvent.event());
                    if(userEvent.event().endsWith("created"))
                        users.put(userEvent.data()._id(), userEvent.data());
                    if (userEvent.event().endsWith("updated")) {
                        User u = userEvent.data();
                        users.remove(u._id());
                        users.put(u._id(), u);
                    }
                    if (userEvent.event().endsWith("deleted")) {
                        users.remove(userEvent.data()._id());
                    }
                }
            )
        );

        subscriber.subscribe(
            this.webSocketBus.buildingEvents(
                    buildingEvent ->
                        buildingEvent.data() != null &&
                            buildingEvent.event().contains(this.gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    buildingEvent -> {
                        logger.info("AGC", "got buildingEvent " + buildingEvent.event());
                        if (buildingEvent.event().endsWith("created")) {
                            buildings.add(buildingEvent.data());
                        }
                        if (buildingEvent.event().endsWith("updated")) {
                            buildings.removeIf(
                                building -> building._id().equals(buildingEvent.data()._id()));
                            buildings.add(buildingEvent.data());
                        }
                        if (buildingEvent.event().endsWith("deleted")) {
                            buildings.removeIf(
                                building -> building._id().equals(buildingEvent.data()._id()));
                        }
                    }
                )
        );

        subscriber.subscribe(
            this.webSocketBus.mapEvents(
                    mapEvent -> mapEvent.data() != null &&
                        mapEvent.data().gameId().equals(this.gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    mapEvent -> {
                        logger.info("AGC", "got mapEvent " + mapEvent.event());
                        if (mapEvent.event().endsWith("created")) {
                            logger.warn("AGC", "got mapEvent " + mapEvent.event());
                        }
                        if (mapEvent.event().endsWith("updated")) {
                            logger.info("AGC", "got mapEvent " + mapEvent.event());
                            this.map.set(mapEvent.data());
                        }
                        if (mapEvent.event().endsWith("deleted")) {
                            logger.warn("AGC", "got mapEvent " + mapEvent.event());
                            this.map.set(null);
                        }
                    },
                    throwable -> logger.error(
                        "AGC",
                        "Error fetching map update for game " + this.gameId,
                        throwable
                    )
                )
        );

        subscriber.subscribe(
            this.webSocketBus.stateEvents(
                    stateEvent -> stateEvent.data() != null &&
                        stateEvent.data().gameId().equals(this.gameId)
                        && stateEvent.data().expectedMoves() != null
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    stateEvent -> {
                        logger.info("AGC", "got stateEvent " + stateEvent.event());
                        logger.info("AGC", "stateEvent data: " + stateEvent.data());
                        this.state.set(stateEvent.data());
                        this.expectedMove.clear();
                        this.expectedMove.addAll(stateEvent.data().expectedMoves());
                    },
                    throwable -> logger.error(
                        "AGC",
                        "Error fetching state update for game " + this.gameId,
                        throwable
                    )
                )
        );

        subscriber.subscribe(
            this.webSocketBus.moveEvents(
                    moveEvent -> moveEvent.data() != null &&
                        moveEvent.data().gameId().equals(this.gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    moveEvent -> {
                        logger.info("AGC", "got moveEvent " + moveEvent.event());
                        if (moveEvent.event().endsWith("created")) {
                            this.move.set(moveEvent.data());
                            this.lastRoll.set(moveEvent.data().roll());
                        }
                    },
                    throwable -> logger.error(
                        "AGC",
                        "Error fetching move update for game " + this.gameId,
                        throwable
                    )
                )
        );
    }

    /**
     * Initializes resource data like images and required resources for structures.
     * This should be called after the cache is constructed and services are available if needed.
     */
    public void initializeResourceData() {
        String basePath = "/de/uniks/stp25/settletp/assets/hud/";
        Image foodImage = new Image(getClass().getResource(basePath + "resource-food.png").toExternalForm());
        Image bioFiberImage = new Image(getClass().getResource(basePath + "resource-biofiber.png").toExternalForm());
        Image carbonFiberImage = new Image(getClass().getResource(basePath + "resource-carbonfiber.png").toExternalForm());
        Image alloysImage = new Image(getClass().getResource(basePath + "resource-alloys.png").toExternalForm());
        Image heliumImage = new Image(getClass().getResource(basePath + "resource-helium.png").toExternalForm());

        // Populate the map
        imageToResourceTypeMapCache.clear(); // Clear in case of re-initialization
        imageToResourceTypeMapCache.put(foodImage, Resources.GRAIN);
        imageToResourceTypeMapCache.put(bioFiberImage, Resources.WOOL);
        imageToResourceTypeMapCache.put(carbonFiberImage, Resources.LUMBER);
        imageToResourceTypeMapCache.put(alloysImage, Resources.BRICK);
        imageToResourceTypeMapCache.put(heliumImage, Resources.ORE);

        // --- Outpost Tooltip Data ---
        outpostResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", foodImage),
            new ResourceDetail("1", bioFiberImage),
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        ));

        // --- Hyperlane Tooltip Data ---
        hyperlaneResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        ));

        // --- Starbase Tooltip Data ---
        starbaseResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("2", foodImage),
            new ResourceDetail("3", heliumImage)
        ));
        logger.info("AGC", "Initialized resource data (images, lists) in cache.");
    }

    /**
     * Returns the list of buildings in the current game.
     *
     * @return ObservableList of Building
     */
    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    /**
     * Returns the list of expected moves in the current game state.
     *
     * @return ObservableList of ExpectedMove
     */
    public ObservableList<ExpectedMove> getExpectedMove() {
        return expectedMove;
    }

    /**
     * Returns the list of players in the current game.
     *
     * @return ObservableList of Player
     */
    public ObservableList<Player> getPlayers() {
        return players;
    }

    /**
     * Returns the map of user IDs to User objects for the current game.
     *
     * @return ObservableMap of user IDs to User
     */
    public ObservableMap<String, User> getUsers() {
        return users;
    }

    /**
     * Returns the property representing the current game map.
     *
     * @return ObjectProperty of Map
     */
    public ObjectProperty<Map> getMap() {
        return map;
    }

    /**
     * Returns the property representing the current move in the game.
     *
     * @return ObjectProperty of Move
     */
    public ObjectProperty<Move> getMove() {
        return move;
    }

    /**
     * Returns the property representing the current game state.
     *
     * @return ObjectProperty of State
     */
    public ObjectProperty<State> getState() {
        return state;
    }

    /**
     * Returns the property representing the current player.
     *
     * @return ObjectProperty of Player
     */
    public ObjectProperty<Player> currentPlayerProperty() {
        return currentPlayer;
    }

    /**
     * Returns the current game ID.
     *
     * @return the game ID as a String
     */
    public String getGameId() {
        return gameId;
    }

    public Player getOwnPlayer() {
        return ownPlayer.get();
    }

    private void clean() {
        gameId = null;
        // Reset property values but keep property instances intact
        map.set(null);
        state.set(null);
        move.set(null);
        currentPlayer.set(null); // Clear currentPlayer on clean

        players.clear();
        users.clear();
        buildings.clear();
        expectedMove.clear();

        // Clear resource data
        if (outpostResourcesCache != null) outpostResourcesCache.clear();
        if (hyperlaneResourcesCache != null) hyperlaneResourcesCache.clear();
        if (starbaseResourcesCache != null) starbaseResourcesCache.clear();
        imageToResourceTypeMapCache.clear();

        subscriber.dispose();
    }

    /**
     * Gets the cached list of resources required for an outpost.
     * @return A list of ResourceDetail objects for outposts.
     */
    public List<ResourceDetail> getOutpostResourcesCache() {
        return outpostResourcesCache;
    }

    /**
     * Gets the cached list of resources required for a hyperlane.
     * @return A list of ResourceDetail objects for hyperlanes.
     */
    public List<ResourceDetail> getHyperlaneResourcesCache() {
        return hyperlaneResourcesCache;
    }

    /**
     * Gets the cached list of resources required for a starbase.
     * @return A list of ResourceDetail objects for starbases.
     */
    public List<ResourceDetail> getStarbaseResourcesCache() {
        return starbaseResourcesCache;
    }

    /**
     * Gets the cached mapping from Image objects to Resources enum types.
     * @return A map where keys are Image objects and values are Resources enums.
     */
    public java.util.Map<Image, Resources> getImageToResourceTypeMapCache() {
        return imageToResourceTypeMapCache;
    }

    /**
     * Updates the currentPlayer property based on the currently logged-in user.
     * If the user is not found among the players, sets currentPlayer to null.
     */
    private void updateCurrentPlayer() {
        User currentUserFromToken = tokenProvider.getCurrentUser();
        if (currentUserFromToken == null) {
            currentPlayer.set(null);
            return;
        }
        String currentUserId = currentUserFromToken._id();
        players.stream()
            .filter(p -> p.userId().equals(currentUserId))
            .findFirst()
            .ifPresentOrElse(
                currentPlayer::set,
                () -> currentPlayer.set(null)
            );
    }

    /**
     * Sets up listeners to update the currentPlayer property whenever
     * the logged-in user or the players list changes.
     */
    private void setupCurrentPlayerUpdater() {
        // Listen to TokenProvider for changes in the logged-in user
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> updateCurrentPlayer());

        // Listen to changes in the players list
        players.addListener((ListChangeListener<Player>) c -> updateCurrentPlayer());
    }
}