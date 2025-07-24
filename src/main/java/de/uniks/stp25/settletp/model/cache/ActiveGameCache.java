package de.uniks.stp25.settletp.model.cache;

import static de.uniks.stp25.settletp.model.enums.Resources.UNKNOWN;
import static de.uniks.stp25.settletp.model.enums.Resources.textureFor;
import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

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
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.DevCardService;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil.VertexKey;
import io.reactivex.rxjava3.core.Observable;
import java.util.ArrayList;
import java.util.Arrays;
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

    // _______ Injects _____________
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    PioneersService pioneersService;
    @Inject
    UserService userService;
    @Inject
    SoundService soundService;
    @Inject
    Subscriber subscriber;
    @Inject
    TokenProvider tokenProvider;

    // _______ Fields ______________
    private String gameId = null;
    private final ObjectProperty<Integer> lastRoll = new SimpleObjectProperty<>(null);
    // Always keep non-null property references so listeners can be attached safely
    private final ObjectProperty<Map> map = new SimpleObjectProperty<>();
    private final ObjectProperty<State> state = new SimpleObjectProperty<>();
    private final ObjectProperty<Move> currentMove = new SimpleObjectProperty<>();
    private final ObjectProperty<String> tradeOriginUserId = new SimpleObjectProperty<>(null);
    private final ObjectProperty<Player> currentPlayer = new SimpleObjectProperty<>(null);

    // Resource data fields
    private List<ResourceDetail> outpostResourcesCache;
    private List<ResourceDetail> hyperlaneResourcesCache;
    private List<ResourceDetail> starbaseResourcesCache;
    private List<ResourceDetail> devCardResourcesCache;
    private final java.util.Map<Image, Resources> imageToResourceTypeMapCache = new HashMap<>(); //2 MAPS USED INLINE IMPORT NEEDED

    // rob information
    private Point3D lastRob;

    // calback for robber position updates
    private Runnable robberDrawCallback;
    public void setRobberDrawCallback(Runnable callback) {
        this.robberDrawCallback = callback;
    }

    public Point3D getLastRob() {
        return lastRob;
    }

    public void setLastRob(Point3D lastRob) {
        logger.debug("AGC", "Robber moved to: {}", lastRob);
        this.lastRob = lastRob;
        if (robberDrawCallback != null) {
            Platform.runLater(robberDrawCallback);
        }
    }


    // _______ ObservableLists _____
    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<Harbor> harbors = FXCollections.observableArrayList();
    private final ObservableList<ExpectedMove> expectedMove = FXCollections.observableArrayList();
    public final ObservableList<Move> moves = FXCollections.observableArrayList();
    private final ObservableMap<String, User> users = FXCollections.observableHashMap();
    private final ObservableMap<Resources, Integer> tradeRatios = FXCollections.observableHashMap();
    private final ObservableList<java.util.Map<String, String>> gameStateLabelMap = FXCollections.observableArrayList();

    // ----------------------------------------Statistics--------------------------------------
    public static final java.util.Map<Resources, Integer> resourcesReceived = new HashMap<>();
    public static final java.util.Map<Resources, Integer> resourcesSpent = new HashMap<>();
    public static final java.util.Map<Integer, Integer> diceValuesRolled = new HashMap<>();
    public static int robbersMoved;
    public static int rounds;
    public static int developmentCardsPlayed;
    public static int victoryCardCount;

    // -----------------------------------------------------------------------------------------
    // Board readiness flag – see field declaration below.

    /* ---------------------------------------------------- readiness flag -------------------- */
    /**
     * Boolean property that becomes {@code true} once the map (including its tiles) has finished
     * loading <em>and</em> the board topology (vertices & roads) has been computed.  UI controllers
     * should only start interactive logic (e.g. previews) after this flag switched to {@code true}.
     * The property switches back to {@code false} whenever the cache is cleaned (e.g. when the user
     * leaves the game).
     */
    private final javafx.beans.property.BooleanProperty boardReady =
        new javafx.beans.property.SimpleBooleanProperty(false);

    /* -----------------------------------------------------------------------------
     *  Pre-computed board topology
     * -------------------------------------------------------------------------- */

    /**
     * Canonical list of every physical vertex (corner) that exists on the current map. A vertex is
     * identified by the cube coordinate of the reference hex (x,y,z) and the side value (0 or 6)
     * that uniquely selects the corner in the REST format.
     * <p>
     * The list is populated <strong>once</strong> after the map has been loaded and then remains
     * unchanged for the entire game session.  UI controllers can therefore create their components
     * exactly once and merely update their visual state when actual Building instances (settlements
     * / cities) are added or removed.
     */
    private final ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> vertexPositions =
        FXCollections.observableArrayList();

    /**
     * Canonical list of every physical road (edge) that exists on the current map.  Each road is
     * represented in its REST coordinate form (x,y,z,side) where {@code side} is one of 3, 7 or 11.
     * The list contains <em>no duplicates</em>; shared edges between two adjacent hexes appear
     * exactly once.
     */
    private final ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> roadPositions =
        FXCollections.observableArrayList();

    // Expose tiles as observable list so UI can fxFor-bind to it
    private final ObservableList<de.uniks.stp25.settletp.model.Tile> tiles = FXCollections.observableArrayList();

    // Trade Fields
    private java.util.Map<Resources, Integer> currentTradeOffer;
    private java.util.Map<Resources, Integer> tradePartnerOffer;


    @Inject
    public ActiveGameCache() {
    }

    /**
     * Active Game Cache setGameId upon setting the gameId the entire cache gets reignited
     *
     * @param gameId the Id as a string
     */
    public void setGameIdAndInit(String gameId) {
        clean();
        this.gameId = gameId;
        init();
        setupCurrentPlayerUpdater();
        initializeResourceData();
        initializeTradeRatios();
        initStats();
    }

    /**
     * Sets the gameId without triggering cache initialization. Useful for tests or scenarios where
     * initialization is not desired.
     */
    public void setGameId(String gameId) {
        this.gameId = gameId;
    }

    private void initStats() {
        rounds = 0;
        robbersMoved = 0;
        developmentCardsPlayed = 0;
        victoryCardCount = 0;
        Arrays.stream(Resources.values()).distinct().filter(r -> !r.equals(UNKNOWN)).forEach(r -> {
            resourcesSpent.put(r, 0);
            resourcesReceived.put(r, 0);
        });
        for (int i = 2; i <= 12; i++) {
            diceValuesRolled.put(i, 0);
        }
    }

    private void updateResourceStatistics(Player oldP, Player newP) {
        resourcesReceived.replaceAll((key, originalValue) -> originalValue + Math.max(
            newP.resources().getOrDefault(key, 0) - oldP.resources().getOrDefault(key, 0), 0)
        );

        // drop does not affect spent resources stats
        if (!moves.isEmpty() && moves.getLast().roll() != 7) {
            resourcesSpent.replaceAll((key, originalValue) -> originalValue + Math.max(
                oldP.resources().getOrDefault(key, 0) - newP.resources().getOrDefault(key, 0), 0)
            );
        }
    }


    /**
     * Initializes the cache by subscribing to player, map, and state updates for the current game.
     * Populates users and sets up WebSocket connections.
     */
    private void init() {
        this.subscriber.subscribe(
            this.pioneersService.getPlayers(this.gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    playerEvent -> {
                        this.players.setAll(playerEvent);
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
                        logger.info("AGC", "Init map in active game cache: {}", mapEvt);
                        this.map.set(mapEvt);

                        // Update tiles observable list
                        this.tiles.setAll(mapEvt.tiles());
                        this.harbors.setAll(mapEvt.harbors());

                        // Pre-compute board topology (vertices & roads) exactly once after the
                        // map has become available.  If the map gets updated later (should not
                        // happen in regular gameplay) we rebuild the lists so they always reflect
                        // the latest board layout.
                        computeBoardTopology();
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

        // save robber position
        state.addListener((obs, oldState, newState) -> {
            if (newState != null && newState.robber() != null) {
                this.setLastRob(newState.robber());
            }
        });

        setWebSocketConnection();
        populateUsersFromPlayers();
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
                        userEvent.stream()
                            .filter(u -> players.stream()
                                .anyMatch(p -> p.userId().equals(u._id())))
                            .forEach(u -> this.users.put(u._id(), u));

                        logger.info("AGC", "Init Users in active game cache ({} / {} players)",
                            users.size(), players.size());
                    }
                )
        );
    }

    /**
     * Sets up WebSocket subscriptions for player, user, building, map, state, and move events to
     * keep the cache in sync with real-time updates.
     */
    private void setWebSocketConnection() {
        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.playerEvents(
                    playerEvent -> playerEvent.data() != null
                        && playerEvent.data().gameId().equals(this.gameId)
                ),
                playerEvt -> logger.info("AGC", "got playerEvent " + playerEvt.event()),
                addEvt -> {
                    Player p = addEvt.data();
                    if (players.stream()
                        .noneMatch(existing -> existing.userId().equals(p.userId()))) {
                        players.add(p);
                        try {
                            User fetched = userService.getUserById(p.userId()).blockingFirst();
                            if (fetched != null) {
                                users.put(p.userId(), fetched);
                            } else {
                                logger.warn("AGC", "Fetched user for id {} is null", p.userId());
                            }
                        } catch (Exception e) {
                            logger.error("AGC", "Error fetching user {} for new player", p.userId(),
                                e);
                        }
                        updateCurrentPlayer();
                    }
                },
                updateEvt -> {
                    Player p = updateEvt.data();
                    if (p.userId().equals(tokenProvider.getCurrentUser()._id())) {
                        updateResourceStatistics(currentPlayer.get(), p);
                    }
                    players.removeIf(existing -> existing.userId().equals(p.userId()));
                    players.add(p);
                    updateCurrentPlayer();
                },
                removeEvt -> {
                    players.removeIf(
                        existing -> existing.userId().equals(removeEvt.data().userId()));
                    updateCurrentPlayer();
                },
                error -> logger.error("WS", "WebSocket error", error)
            )
        );

        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.userEvents(
                    userEvent -> userEvent.data() != null
                        && players.stream().anyMatch(p -> p.userId().equals(userEvent.data()._id()))
                ),
                userEvt -> logger.info("AGC", "got userEvent " + userEvt.event()),
                addEvt -> users.put(addEvt.data()._id(), addEvt.data()),
                updateEvt -> {
                    users.remove(updateEvt.data()._id());
                    users.put(updateEvt.data()._id(), updateEvt.data());
                },
                removeEvt -> users.remove(removeEvt.data()._id()),
                error -> logger.error("WS", "WebSocket error", error)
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
                            // Remove any optimistic placeholder OR any already present version of
                            // the *same logical* building before adding the authoritative
                            // instance. For roads, the same physical road can be referenced by
                            // two adjacent tiles with different cube coordinates.  Therefore, we
                            // must de-duplicate not only by the exact (x,y,z,side) tuple but by
                            // the canonical road identity shared by both representations.  This
                            // avoids the situation where two road components with slightly
                            // different coordinates are rendered on top of each other.

                            buildings.removeIf(existing -> {
                                // Fast path: identical record (previous optimistic placeholder)
                                boolean identical = existing.x() == buildingEvent.data().x()
                                    && existing.y() == buildingEvent.data().y()
                                    && existing.z() == buildingEvent.data().z()
                                    && existing.side() == buildingEvent.data().side()
                                    && existing.type() == buildingEvent.data().type();

                                if (identical) {
                                    return true;
                                }

                                // For roads we also remove an entry that represents the same
                                // physical road but from the neighbour tile.
                                if (existing.type() == BuildingEnum.ROAD
                                    && buildingEvent.data().type() == BuildingEnum.ROAD) {
                                    String canonicalExisting = canonicalRoadKey(existing);
                                    String canonicalIncoming = canonicalRoadKey(
                                        buildingEvent.data());
                                    return canonicalExisting.equals(canonicalIncoming);
                                }

                                return false;
                            });
                            if (buildingEvent.data().type()
                                == de.uniks.stp25.settletp.model.enums.BuildingEnum.ROAD) {
                                logger.info("Road",
                                    "BuildingEvent  type=ROAD  x={} y={} z={} side={}",
                                    buildingEvent.data().x(), buildingEvent.data().y(),
                                    buildingEvent.data().z(), buildingEvent.data().side());
                            }
                            buildings.add(buildingEvent.data());
                        }
                        if (buildingEvent.event().endsWith("updated")) {
                            // Safely remove the building with the same id (ids may be null
                            // for freshly created client-side objects). Using
                            // Objects.equals prevents a NullPointerException when either id
                            // is null.
                            buildings.removeIf(
                                building -> java.util.Objects.equals(
                                    building._id(),
                                    buildingEvent.data()._id()));
                            buildings.add(buildingEvent.data());
                        }
                        if (buildingEvent.event().endsWith("deleted")) {
                            buildings.removeIf(
                                building -> java.util.Objects.equals(
                                    building._id(),
                                    buildingEvent.data()._id()));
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
                            this.tiles.setAll(mapEvent.data().tiles());

                            // Rebuild topology lists so listeners stay consistent with the new
                            // map layout.
                            computeBoardTopology();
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
            subscribeEvent(
                this.webSocketBus.moveEvents(
                    moveEvent -> moveEvent.data() != null &&
                        moveEvent.event().contains(this.gameId)
                ),
                moveEvent -> logger.info("AGC", "got moveEvent " + moveEvent.event()),
                addEvt -> {
                    this.currentMove.set(addEvt.data());
                    if (!(addEvt.data().action().equals("founding-roll") || addEvt.data().action()
                        .equals("offer")) || (moves.isEmpty())) {
                        this.moves.add(addEvt.data());
                    }

                    // add rolled value to stats
                    if (addEvt.data().action().equals("roll")) {
                        diceValuesRolled.compute(addEvt.data().roll(),
                            (k, v) -> v == null ? 1 : v + 1);
                    }

                    // track development cards played
                    if (addEvt.data().action().equals("knight") ||
                        addEvt.data().action().equals("monopoly") ||
                        addEvt.data().action().equals("year-of-plenty") ||
                        addEvt.data().action().equals("road-building")) {
                        developmentCardsPlayed++;
                    }

                    victoryCardCount = updateCurrentPlayerVictoryPointCards();

                    if (addEvt.data().action().equals("build")
                        && addEvt.data().resources() != null) {
                        currentTradeOffer = addEvt.data().resources();
                    } else if ((addEvt.data().action().equals("build")
                        || addEvt.data().action().equals("founding-settlement-1")
                        || addEvt.data().action().equals("founding-settlement-2")
                        || addEvt.data().action().equals("founding-road-1")
                        || addEvt.data().action().equals("founding-road-2"))
                        && addEvt.data().building() != null) {
                        soundService.playSoundEffect(SoundEnum.PLACEMENT_SOUND);
                    } else if (!addEvt.data().action().equals("offer")) {
                        currentTradeOffer = null;
                        tradeOriginUserId.set(addEvt.data().userId());
                    }

                    if (addEvt.data().action().equals("offer")) {
                        tradePartnerOffer = Resources.invert(addEvt.data().resources());
                    }

                },
                updateEvt -> {
                    // Replace the move with the same id. Protect against null ids.
                    moves.removeIf(existing -> java.util.Objects.equals(
                        existing._id(), updateEvt.data()._id()));
                    moves.add(updateEvt.data());
                },
                removeEvt -> moves.removeIf(
                    existing -> java.util.Objects.equals(
                        existing._id(), removeEvt.data()._id())),
                error -> logger.error(
                    "AGC",
                    "Error fetching move update for game " + this.gameId,
                    error
                )
            )
        );

    }

    /**
     * Counts the number of victory point development cards the current player has.
     * Victory point cards are not "played out" but remain in the player's hand.
     *
     * @return The number of victory point cards the current player has
     */
    public int updateCurrentPlayerVictoryPointCards() {
        Player currentPlayer = this.currentPlayer.get();
        if (currentPlayer == null || currentPlayer.developmentCards() == null) {
            return 0;
        }

        int victoryPointCards = 0;
        for (var devCard : currentPlayer.developmentCards()) {
            if ("victory-point".equals(devCard.type())) {
                victoryPointCards++;
            }
        }

        return victoryPointCards;
    }

    private void setMove(Move move, ObjectProperty<Move> moveProperty) {
        logger.info("AGC", "Setting move in ActiveGameCache: " + move);
        moveProperty.set(move);
    }

    /**
     * Initializes the trade ratio map with 4:1 for each resource.
     */
    private void initializeTradeRatios() {
        tradeRatios.clear();
        tradeRatios.put(Resources.GRAIN, 4);
        tradeRatios.put(Resources.WOOL, 4);
        tradeRatios.put(Resources.LUMBER, 4);
        tradeRatios.put(Resources.BRICK, 4);
        tradeRatios.put(Resources.ORE, 4);
    }


    /**
     * Initializes resource data like images and required resources for structures. This should be
     * called after the cache is constructed and services are available if needed.
     */
    public void initializeResourceData() {
        Image foodImage = textureFor(Resources.GRAIN);
        Image bioFiberImage = textureFor(Resources.WOOL);
        Image carbonFiberImage = textureFor(Resources.LUMBER);
        Image alloysImage = textureFor(Resources.BRICK);
        Image heliumImage = textureFor(Resources.ORE);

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

        // --- DevCard Tooltip Data ---
        devCardResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", heliumImage),
            new ResourceDetail("1", bioFiberImage),
            new ResourceDetail("1", foodImage)
        ));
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
    public ObservableList<ExpectedMove> getExpectedMoves() {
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
     * @param gameId   current gameId
     * @param playerId playerId that should return the player-object
     * @return Observable of the player
     */
    public Observable<Player> getPlayer(String gameId, String playerId) {
        return this.pioneersService
            .getPlayer(gameId, playerId)
            .observeOn(FulibFxApp.FX_SCHEDULER);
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
     * Returns the tiles
     *
     * @return ObservableList of Tile
     */
    public ObservableList<Tile> getTiles() {
        return tiles;
    }

    public ObservableList<Harbor> getHarbors() {
        return harbors;
    }

    /**
     * returns the total amount of the players resources, disregarding the type
     *
     * @param player object of the current game
     * @return primitive int value
     */
    public int getSizeRessources(Player player) {
        return 0;
    }

    // ---------------------------------------------------------------------
    //  Board topology accessors
    // ---------------------------------------------------------------------

    /**
     * Returns an <strong>immutable view</strong> of all vertex positions that exist on the current
     * map. The returned list itself is observable so UI code can attach listeners, but callers
     * must
     * <em>not</em> modify its content.
     */
    public ObservableList<VertexKey> getVertexPositions() {
        return FXCollections.unmodifiableObservableList(vertexPositions);
    }

    /**
     * Returns an <strong>immutable view</strong> of all road positions that exist on the current
     * map.
     */
    public ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> getRoadPositions() {
        return FXCollections.unmodifiableObservableList(roadPositions);
    }

    public ObjectProperty<Map> getMap() {
        return map;
    }

    /**
     * Returns the property representing the current move in the game.
     *
     * @return ObjectProperty of Move
     */
    public ObjectProperty<Move> getCurrentMove() {
        return currentMove;
    }

    public ObjectProperty<String> getTradeOriginUserId() {
        return tradeOriginUserId;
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
     * Returns a canonical identifier for a road that is identical irrespective of which of the two
     * adjacent tiles is used to specify it. The algorithm mirrors the one used in
     * BoardRendererOptimized so that the same physical road is always mapped to the same key.
     *
     * @param b Building instance (road or other).
     * @return Canonical key string.
     */
    public static String canonicalRoadKey(de.uniks.stp25.settletp.model.Building b) {
        if (b == null) {
            return "";
        }

        // For non-road types, the exact tuple is unique already.
        String format = String.format("%d,%d,%d|%d", b.x(), b.y(), b.z(), b.side());
        if (b.type() != BuildingEnum.ROAD) {
            return format;
        }

        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToEdgeIndex(b.side());
        if (edgeIdx < 0) {
            return format;
        }

        // Current tile (axial)
        de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(b.x(), b.z());

        // Neighbouring tile sharing the road
        de.uniks.stp25.settletp.util.HexGridUtil.Axial neighbour =
            de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial).get(edgeIdx);

        int nx = neighbour.q();
        int nz = neighbour.r();
        int ny = -nx - nz;

        int cmp = de.uniks.stp25.settletp.util.HexGridUtil.compareCubeCoords(
            b.x(), b.y(), b.z(), nx, ny, nz);

        int ax, ay, az, bx, by, bz;
        if (cmp <= 0) {
            ax = b.x();
            ay = b.y();
            az = b.z();
            bx = nx;
            by = ny;
            bz = nz;
        } else {
            ax = nx;
            ay = ny;
            az = nz;
            bx = b.x();
            by = b.y();
            bz = b.z();
        }

        return ax + "," + ay + "," + az + "|" + bx + "," + by + "," + bz;
    }

    // Added getter for currentPlayer property

    /**
     * Returns the property representing the current player.
     *
     * @return ObjectProperty of Player
     */
    public ObjectProperty<Player> getCurrentPlayerProperty() {
        return currentPlayer;
    }

    /**
     * Returns the property representing the last rolled number in the game.
     *
     * @return ObjectProperty of Integer
     */
    public ObjectProperty<Integer> getLastRollProperty() {
        return lastRoll;
    }

    /**
     * Returns the current game ID.
     *
     * @return the game ID as a String
     */
    public String getGameId() {
        return gameId;
    }

    // -----------------------------------------------------------------------------------------
    // Board readiness property
    // -----------------------------------------------------------------------------------------

    public javafx.beans.property.ReadOnlyBooleanProperty boardReadyProperty() {
        return boardReady;
    }

    public boolean isBoardReady() {
        return boardReady.get();
    }

    /**
     * Cleans the cache by resetting all properties and clearing all lists and maps. Disposes of all
     * active subscriptions.
     */
    public void clean() {
        logger.debug("AGS", "Cleaning up");

        gameId = null;
        lastRob = null;
        robberDrawCallback = null;
        // Reset property values but keep property instances intact
        map.set(null);
        currentMove.set(null);
        currentPlayer.set(null); // Clear currentPlayer on clean
        state.set(null);

        players.clear();
        users.clear();
        buildings.clear();
        expectedMove.clear();
        moves.clear();
        tiles.clear();
        roadPositions.clear();
        vertexPositions.clear();
        harbors.clear();
        tradeRatios.clear(); // Reset trade ratios to prevent carrying over harbor bonuses

        boardReady.set(false);

        // Clear resource data
        if (outpostResourcesCache != null) {
            outpostResourcesCache.clear();
        }
        if (hyperlaneResourcesCache != null) {
            hyperlaneResourcesCache.clear();
        }
        if (starbaseResourcesCache != null) {
            starbaseResourcesCache.clear();
        }
        if (devCardResourcesCache != null) {
            devCardResourcesCache.clear();
        }
        imageToResourceTypeMapCache.clear();

        subscriber.dispose();
    }

    /**
     * Gets the cached list of resources required for an outpost.
     *
     * @return A list of ResourceDetail objects for outposts.
     */
    public List<ResourceDetail> getOutpostResourcesCache() {
        return outpostResourcesCache;
    }

    /**
     * Gets the cached list of resources required for a hyperlane.
     *
     * @return A list of ResourceDetail objects for hyperlanes.
     */
    public List<ResourceDetail> getHyperlaneResourcesCache() {
        return hyperlaneResourcesCache;
    }

    /**
     * Gets the cached list of resources required for a starbase.
     *
     * @return A list of ResourceDetail objects for starbases.
     */
    public List<ResourceDetail> getStarbaseResourcesCache() {
        return starbaseResourcesCache;
    }

    /**
     * Gets the cached list of resources required for a development card.
     *
     * @return A list of ResourceDetail objects for dev cards.
     */
    public List<ResourceDetail> getDevCardResourcesCache() {
        return devCardResourcesCache;
    }

    /**
     * Gets the cached mapping from Image objects to Resources enum types.
     *
     * @return A map where keys are Image objects and values are Resources enums.
     */
    public java.util.Map<Image, Resources> getImageToResourceTypeMapCache() {
        return imageToResourceTypeMapCache;
    }

    /**
     * Updates the currentPlayer property based on the currently logged-in user. If the user is not
     * found among the players, sets currentPlayer to null.
     */
    private void updateCurrentPlayer() {
        User currentUserFromToken = tokenProvider.getCurrentUser();
        if (currentUserFromToken == null) {
            currentPlayer.set(null);
            return;
        }
        String currentUserId = currentUserFromToken._id();
        Platform .runLater(() -> {
            players.stream()
                .filter(p -> p.userId().equals(currentUserId))
                .findFirst()
                .ifPresentOrElse(
                    currentPlayer::set,
                    () -> currentPlayer.set(null)
                );
        });
    }

    /**
     * Sets up listeners to update the currentPlayer property whenever the logged-in user or the
     * players list changes.
     */
    private void setupCurrentPlayerUpdater() {
        // Listen to TokenProvider for changes in the logged-in user
        tokenProvider.currentUserProperty()
            .addListener((obs, oldUser, newUser) -> updateCurrentPlayer());

        // Listen to changes in the players list
        players.addListener((ListChangeListener<Player>) c -> updateCurrentPlayer());
    }

    /* ---------------------------------------------------------------------
     *  Board topology calculation
     * ------------------------------------------------------------------ */

    /**
     * Rebuilds {@link #vertexPositions} and {@link #roadPositions} from the current map. Performs
     * deduplication so every physical vertex / road is present exactly once. Invoked when the map
     * gets loaded for the first time or whenever the server pushes a map update.
     */
    private void computeBoardTopology() {
        if (this.map.get() == null || this.map.get().tiles() == null) {
            return; // map not yet available
        }

        java.util.Set<String> uniqueVertexKeys = new java.util.HashSet<>();
        java.util.Set<String> uniqueRoadKeys = new java.util.HashSet<>();

        java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> newVertices =
            new java.util.ArrayList<>();
        java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> newRoads =
            new java.util.ArrayList<>();

        for (de.uniks.stp25.settletp.model.Tile t : this.map.get().tiles()) {
            int q = t.x();
            int r = t.z();

            // --- vertices ---------------------------------------------------
            for (de.uniks.stp25.settletp.util.HexGridUtil.VertexKey vk :
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateAdjacentVertices(q, r)) {
                String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
                if (uniqueVertexKeys.add(key)) {
                    newVertices.add(vk);
                }
            }

            // --- roads ------------------------------------------------------
            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk :
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateAdjacentRoads(q, r)) {

                // Canonicalise so each physical edge appears only once.
                String canonKey = canonicalRoadKey(rk);
                if (uniqueRoadKeys.add(canonKey)) {
                    newRoads.add(rk);
                }
            }
        }

        // Update observable lists atomically so listeners receive proper change events.
        vertexPositions.setAll(newVertices);
        roadPositions.setAll(newRoads);

        // Signal that the board is now fully described and ready for interaction
        boardReady.set(!vertexPositions.isEmpty() && !roadPositions.isEmpty());
    }

    /**
     * Returns a canonical identifier for a road specified by
     * {@link de.uniks.stp25.settletp.util.HexGridUtil.RoadKey}. Uses the same algorithm as
     * {@link #canonicalRoadKey(de.uniks.stp25.settletp.model.Building)} so that both helpers stay
     * interchangeable.
     */
    private static String canonicalRoadKey(de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk) {
        if (rk == null) {
            return "";
        }

        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToEdgeIndex(rk.side());
        if (edgeIdx < 0) {
            return rk.x() + "," + rk.y() + "," + rk.z() + "|" + rk.side();
        }

        de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(rk.x(), rk.z());
        de.uniks.stp25.settletp.util.HexGridUtil.Axial neighbour =
            de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial).get(edgeIdx);

        int nx = neighbour.q();
        int nz = neighbour.r();
        int ny = -nx - nz;

        int cmp = de.uniks.stp25.settletp.util.HexGridUtil.compareCubeCoords(
            rk.x(), rk.y(), rk.z(), nx, ny, nz);

        int ax, ay, az, bx, by, bz;
        if (cmp <= 0) {
            ax = rk.x();
            ay = rk.y();
            az = rk.z();
            bx = nx;
            by = ny;
            bz = nz;
        } else {
            ax = nx;
            ay = ny;
            az = nz;
            bx = rk.x();
            by = rk.y();
            bz = rk.z();
        }

        return ax + "," + ay + "," + az + "|" + bx + "," + by + "," + bz;
    }

    public ObservableList<Move> getMoves() {
        return moves;
    }

    public void setGameStateLabelMap(java.util.Map<String, String> labelMap) {
        this.gameStateLabelMap.addFirst(labelMap);
    }

    public ObservableList<java.util.Map<String, String>> getGameStateLabelMap() {
        return gameStateLabelMap;
    }

    public java.util.Map<Resources, Integer> getCurrentTradeOffer() {
        return currentTradeOffer;
    }

    public void setCurrentTradeOffer(java.util.Map<Resources, Integer> currentTradeOffer) {
        this.currentTradeOffer = currentTradeOffer;
    }

    public ObservableMap<Resources, Integer> getTradeRatios() {
        return tradeRatios;
    }

    public java.util.Map<Resources, Integer> getTradePartnerOffer() {
        return tradePartnerOffer;
    }

    public User getUserById(String s) {
        return users.computeIfAbsent(s, userId -> {
            try {
                User user = userService.getUserById(userId).blockingFirst();
                users.put(userId, user);
                return user;
            } catch (Exception e) {
                logger.error("AGC", "Error fetching user by id: " + userId, e);
                return null;
            }
        });
    }
}
