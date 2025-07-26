package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
import io.reactivex.rxjava3.core.Observable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.scene.image.Image;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class ActiveGameCache {

    private static final AppLogger logger = AppLogger.of(ActiveGameCache.class);

    // Injected split cache components
    @Inject
    GameStatisticsCache statisticsCache;
    @Inject
    GameResourceCache resourceCache;
    @Inject
    public GameBoardCache boardCache;
    @Inject
    GameWebSocketManager webSocketManager;

    // Other injected services
    @Inject
    PioneersService pioneersService;
    @Inject
    UserService userService;
    @Inject
    Subscriber subscriber;
    @Inject
    TokenProvider tokenProvider;

    // Core game data
    private String gameId = null;
    private final ObjectProperty<Integer> lastRoll = new SimpleObjectProperty<>(null);
    private final ObjectProperty<State> state = new SimpleObjectProperty<>();
    private final ObjectProperty<Move> currentMove = new SimpleObjectProperty<>();
    private final ObjectProperty<String> tradeOriginUserId = new SimpleObjectProperty<>(null);
    private final ObjectProperty<Player> currentPlayer = new SimpleObjectProperty<>(null);

    // Observable collections
    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<ExpectedMove> expectedMove = FXCollections.observableArrayList();
    public final ObservableList<Move> moves = FXCollections.observableArrayList();
    private final ObservableMap<String, User> users = FXCollections.observableHashMap();
    private final ObservableList<java.util.Map<String, String>> gameStateLabelMap = FXCollections.observableArrayList();

    // Fallback maps for test compatibility when dependencies aren't injected
    private final java.util.Map<Image, Resources> fallbackImageToResourceMap = new HashMap<>();
    private final ObservableMap<Resources, Integer> fallbackTradeRatios = FXCollections.observableHashMap();

    @Inject
    public ActiveGameCache() {
        // Initialize fallback trade ratios with default 4:1 ratios for tests
        fallbackTradeRatios.put(Resources.GRAIN, 4);
        fallbackTradeRatios.put(Resources.WOOL, 4);
        fallbackTradeRatios.put(Resources.LUMBER, 4);
        fallbackTradeRatios.put(Resources.BRICK, 4);
        fallbackTradeRatios.put(Resources.ORE, 4);
    }

    /**
     * Active Game Cache setGameId upon setting the gameId the entire cache gets reignited
     */
    public void setGameIdAndInit(String gameId) {
        clean();
        this.gameId = gameId;
        init();
        setupCurrentPlayerUpdater();
        resourceCache.initializeResourceData();
        resourceCache.initializeTradeRatios();
        statisticsCache.initStats();
    }

    /**
     * Sets the gameId without triggering cache initialization.
     */
    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    /**
     * Initializes the cache by subscribing to initial data and setting up WebSocket connections.
     */
    private void init() {
        // Initialize players
        subscriber.subscribe(
            pioneersService.getPlayers(gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    playerEvent -> {
                        players.setAll(playerEvent);
                        updateCurrentPlayer();
                        logger.info("AGC", "Init player in active game cache");
                    }
                )
        );

        // Initialize map
        subscriber.subscribe(
            pioneersService.getMap(gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    mapEvt -> {
                        logger.info("AGC", "Init map in active game cache: {}", mapEvt);
                        boardCache.updateMap(mapEvt);
                    },
                    throwable -> logger.error("AGC", "Error fetching map for game {}", gameId,
                        throwable)
                )
        );

        // Initialize state
        subscriber.subscribe(
            pioneersService.getState(gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    state -> {
                        logger.info("AGC", "Init state in active game cache: {}", state);
                        this.state.set(state);
                        expectedMove.clear();
                        if (state.expectedMoves() != null) {
                            expectedMove.addAll(state.expectedMoves());
                        }
                    },
                    throwable -> logger.error("AGC", "Error fetching state for game {}", gameId,
                        throwable)
                )
        );

        // Listen for robber position updates from state
        state.addListener((obs, oldState, newState) -> {
            if (newState != null && newState.robber() != null) {
                boardCache.setLastRob(newState.robber());
            }
        });

        // Initialize users
        populateUsersFromPlayers();

        // Setup WebSocket connections
        webSocketManager.initializeWebSocketConnections(
            gameId, players, users, buildings, expectedMove, moves,
            currentMove, state, tradeOriginUserId, currentPlayer
        );
    }

    /**
     * Populates the users map with User objects for all players in the current game.
     */
    private void populateUsersFromPlayers() {
        subscriber.subscribe(
            userService.getUsers()
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    userEvent -> {
                        userEvent.stream()
                            .filter(u -> players.stream()
                                .anyMatch(p -> p.userId().equals(u._id())))
                            .forEach(u -> users.put(u._id(), u));

                        logger.info("AGC", "Init Users in active game cache ({} / {} players)",
                            users.size(), players.size());
                    }
                )
        );
    }

    /**
     * Updates the currentPlayer property based on the currently logged-in user.
     */
    private void updateCurrentPlayer() {
        User currentUserFromToken = tokenProvider.getCurrentUser();
        if (currentUserFromToken == null) {
            currentPlayer.set(null);
            return;
        }
        String currentUserId = currentUserFromToken._id();
        Platform.runLater(() -> players.stream()
            .filter(p -> p.userId().equals(currentUserId))
            .findFirst()
            .ifPresentOrElse(
                currentPlayer::set,
                () -> currentPlayer.set(null)
            ));
    }

    /**
     * Sets up listeners to update the currentPlayer property.
     */
    private void setupCurrentPlayerUpdater() {
        tokenProvider.currentUserProperty()
            .addListener((obs, oldUser, newUser) -> updateCurrentPlayer());
        players.addListener((ListChangeListener<Player>) c -> updateCurrentPlayer());
    }

    /**
     * Cleans the cache by resetting all properties and clearing all lists and maps.
     */
    public void clean() {
        logger.debug("AGC", "Cleaning up");

        gameId = null;

        // Reset properties
        state.set(null);
        currentMove.set(null);
        currentPlayer.set(null);
        tradeOriginUserId.set(null);
        lastRoll.set(null);

        // Clear collections
        players.clear();
        users.clear();
        buildings.clear();
        expectedMove.clear();
        moves.clear();
        gameStateLabelMap.clear();

        // Clean split cache components
        resourceCache.clean();
        boardCache.clean();

        // Dispose WebSocket connections
        webSocketManager.dispose();
        subscriber.dispose();
    }

    // Delegation methods to maintain the same public API

    // Statistics methods
    public int updateCurrentPlayerVictoryPointCards() {
        statisticsCache.updateVictoryCardCount(currentPlayer.get());
        return GameStatisticsCache.victoryCardCount;
    }

    // Resource methods
    public List<ResourceDetail> getOutpostResourcesCache() {
        return resourceCache != null ? resourceCache.getOutpostResourcesCache() : new ArrayList<>();
    }

    public List<ResourceDetail> getHyperlaneResourcesCache() {
        return resourceCache != null ? resourceCache.getHyperlaneResourcesCache()
            : new ArrayList<>();
    }

    public List<ResourceDetail> getStarbaseResourcesCache() {
        return resourceCache != null ? resourceCache.getStarbaseResourcesCache()
            : new ArrayList<>();
    }

    public List<ResourceDetail> getDevCardResourcesCache() {
        return resourceCache != null ? resourceCache.getDevCardResourcesCache() : new ArrayList<>();
    }

    public java.util.Map<Image, Resources> getImageToResourceTypeMapCache() {
        return resourceCache != null ? resourceCache.getImageToResourceTypeMapCache()
            : fallbackImageToResourceMap;
    }

    public ObservableMap<Resources, Integer> getTradeRatios() {
        if (resourceCache != null) {
            return resourceCache.getTradeRatios();
        }
        // Fallback for tests - create a simple observable map with default 4:1 ratios
        return fallbackTradeRatios;
    }

    public java.util.Map<Resources, Integer> getCurrentTradeOffer() {
        return resourceCache != null ? resourceCache.getCurrentTradeOffer() : null;
    }

    public void setCurrentTradeOffer(java.util.Map<Resources, Integer> currentTradeOffer) {
        if (resourceCache != null) {
            resourceCache.setCurrentTradeOffer(currentTradeOffer);
        }
    }

    public java.util.Map<Resources, Integer> getTradePartnerOffer() {
        return resourceCache != null ? resourceCache.getTradePartnerOffer() : null;
    }

    // Board methods
    public ObjectProperty<Map> getMap() {
        return boardCache.getMap();
    }

    public ObservableList<Tile> getTiles() {
        return boardCache.getTiles();
    }

    public ObservableList<Harbor> getHarbors() {
        return boardCache.getHarbors();
    }

    public ObservableList<VertexKey> getVertexPositions() {
        return boardCache.getVertexPositions();
    }

    public ObservableList<RoadKey> getRoadPositions() {
        return boardCache.getRoadPositions();
    }

    public javafx.beans.property.ReadOnlyBooleanProperty boardReadyProperty() {
        return boardCache.boardReadyProperty();
    }

    public boolean isBoardReady() {
        return boardCache.isBoardReady();
    }

    public Point3D getLastRob() {
        return boardCache.getLastRob();
    }

    public void setLastRob(Point3D lastRob) {
        boardCache.setLastRob(lastRob);
    }

    public void setRobberDrawCallback(Runnable callback) {
        boardCache.setRobberDrawCallback(callback);
    }

    public static String canonicalRoadKey(Building b) {
        return GameBoardCache.canonicalRoadKey(b);
    }

    // Direct accessors for collections and properties
    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    public ObservableList<ExpectedMove> getExpectedMoves() {
        return expectedMove;
    }

    public ObservableList<Player> getPlayers() {
        return players;
    }

    public Observable<Player> getPlayer(String gameId, String playerId) {
        return pioneersService.getPlayer(gameId, playerId).observeOn(FulibFxApp.FX_SCHEDULER);
    }

    public ObservableMap<String, User> getUsers() {
        return users;
    }

    public int getSizeRessources(Player player) {
        return 0;
    }

    public ObjectProperty<Move> getCurrentMove() {
        return currentMove;
    }

    public ObjectProperty<String> getTradeOriginUserId() {
        return tradeOriginUserId;
    }

    public ObjectProperty<State> getState() {
        return state;
    }

    public ObjectProperty<Player> getCurrentPlayerProperty() {
        return currentPlayer;
    }

    public ObjectProperty<Integer> getLastRollProperty() {
        return lastRoll;
    }

    public String getGameId() {
        return gameId;
    }

    public ObservableList<Move> getMoves() {
        return moves;
    }

    public void setGameStateLabelMap(java.util.Map<String, String> labelMap) {
        gameStateLabelMap.addFirst(labelMap);
    }

    public ObservableList<java.util.Map<String, String>> getGameStateLabelMap() {
        return gameStateLabelMap;
    }

    public User getUserById(String userId) {
        return users.computeIfAbsent(userId, id -> {
            try {
                User user = userService.getUserById(id).blockingFirst();
                users.put(id, user);
                return user;
            } catch (Exception e) {
                logger.error("AGC", "Error fetching user by id: " + id, e);
                return null;
            }
        });
    }
}
