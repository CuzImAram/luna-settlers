package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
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
    TokenProvider tokenProvider; // Injected TokenProvider

    // _______ Fields ______________

    private String gameId = null;

    // Always keep non-null property references so listeners can be attached safely
    private final ObjectProperty<Map> map = new SimpleObjectProperty<>();
    private final ObjectProperty<State> state = new SimpleObjectProperty<>();
    private final ObjectProperty<Move> move = new SimpleObjectProperty<>();
    private final ObjectProperty<Player> currentPlayer = new SimpleObjectProperty<>(null); // Added currentPlayer property
    // _______ ObservableLists _____

    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<ExpectedMove> expectedMove = FXCollections.observableArrayList();
    private final ObservableMap<String ,User> users = FXCollections.observableHashMap();

    /* -----------------------------------------------------------------------------
     *  Pre-computed board topology
     * -------------------------------------------------------------------------- */

    /**
     * Canonical list of every physical vertex (corner) that exists on the current map. A vertex is
     * identified by the cube coordinate of the reference hex (x,y,z) and the side value (0 or 6)
     * that uniquely selects the corner in the REST format.
     * <p>
     * The list is populated <strong>once</strong> after the map has been loaded and then remains
     * unchanged for the entire game session.  UI controllers can therefore create their
     * components exactly once and merely update their visual state when actual Building instances
     * (settlements / cities) are added or removed.
     */
    private final ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> vertexPositions =
        FXCollections.observableArrayList();

    /**
     * Canonical list of every physical road (edge) that exists on the current map.  Each road is
     * represented in its REST coordinate form (x,y,z,side) where {@code side} is one of 3, 7 or
     * 11. The list contains <em>no duplicates</em>; shared edges between two adjacent hexes appear
     * exactly once.
     */
    private final ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> roadPositions =
        FXCollections.observableArrayList();

    // Expose tiles as observable list so UI can fxFor-bind to it
    private final ObservableList<de.uniks.stp25.settletp.model.Tile> tiles = FXCollections.observableArrayList();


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
        setupCurrentPlayerUpdater(); // Call new method to setup currentPlayer updates
    }

    private void init() {
        System.out.println("Im called");
        this.subscriber.subscribe(
            this.pioneersService.getPlayers(this.gameId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    playerEvent -> {
                        this.players.setAll(playerEvent);
                        populateUsersFromPlayers();
                        updateCurrentPlayer(); // Update currentPlayer after initial load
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

                        // Update tiles observable list
                        this.tiles.setAll(mapEvt.tiles());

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
        setWebSocketConnection();
    }

    private void populateUsersFromPlayers() {
        this.subscriber.subscribe(
            this.userService.getUsers()
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    userEvent -> {
                        userEvent.stream().filter(u -> players.stream().anyMatch(p -> p.userId().equals(u._id()))).forEach(u -> {
                            this.users.put(u._id(), u);
                        });
                        logger.info("AGC", "Init Users in active game cache");
                    }
                )
        );
    }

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
                                updateCurrentPlayer(); // Update currentPlayer on player created
                            }
                        }
                        if (playerEvent.event().endsWith("updated")) {
                            Player p = playerEvent.data();
                            players.removeIf(existing -> existing.userId().equals(p.userId()));
                            players.add(p);
                            updateCurrentPlayer(); // Update currentPlayer on player updated
                        }
                        if (playerEvent.event().endsWith("deleted")) {
                            players.removeIf(
                                existing -> existing.userId().equals(playerEvent.data().userId()));
                            updateCurrentPlayer(); // Update currentPlayer on player deleted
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
                                if (existing.type() == BuildingEnum.ROAD && buildingEvent.data().type() == BuildingEnum.ROAD) {
                                    String canonicalExisting = canonicalRoadKey(existing);
                                    String canonicalIncoming = canonicalRoadKey(buildingEvent.data());
                                    return canonicalExisting.equals(canonicalIncoming);
                                }

                                return false;
                            });
                            if (buildingEvent.data().type() == de.uniks.stp25.settletp.model.enums.BuildingEnum.ROAD) {
                                logger.info("Road", "BuildingEvent  type=ROAD  x={} y={} z={} side={}",
                                    buildingEvent.data().x(), buildingEvent.data().y(), buildingEvent.data().z(), buildingEvent.data().side());
                            }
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
            this.webSocketBus.moveEvents(
                    moveEvent -> moveEvent.data() != null &&
                        moveEvent.data().gameId().equals(this.gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    moveEvent -> {
                        logger.info("AGC", "got moveEvent " + moveEvent.event());
                        if (moveEvent.event().endsWith("created")) {
                            this.move.set(moveEvent.data());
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

    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    public ObservableList<ExpectedMove> getExpectedMove() {
        return expectedMove;
    }

    public ObservableList<Player> getPlayers() {
        return players;
    }

    public ObservableList<de.uniks.stp25.settletp.model.Tile> getTiles() {
        return tiles;
    }

    public ObservableMap<String, User> getUsers() {
        return users;
    }

    // ---------------------------------------------------------------------
    //  Board topology accessors
    // ---------------------------------------------------------------------

    /**
     * Returns an <strong>immutable view</strong> of all vertex positions that exist on the current
     * map. The returned list itself is observable so UI code can attach listeners, but callers
     * must <em>not</em> modify its content.
     */
    public ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> getVertexPositions() {
        return javafx.collections.FXCollections.unmodifiableObservableList(vertexPositions);
    }

    /**
     * Returns an <strong>immutable view</strong> of all road positions that exist on the current
     * map.
     */
    public ObservableList<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> getRoadPositions() {
        return javafx.collections.FXCollections.unmodifiableObservableList(roadPositions);
    }

    public ObjectProperty<Map> getMap() {
        return map;
    }

    public ObjectProperty<Move> getMove() {
        return move;
    }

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
        if (b.type() != BuildingEnum.ROAD) {
            return String.format("%d,%d,%d|%d", b.x(), b.y(), b.z(), b.side());
        }

        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToEdgeIndex(b.side());
        if (edgeIdx < 0) {
            return String.format("%d,%d,%d|%d", b.x(), b.y(), b.z(), b.side());
        }

        // Current tile (axial)
        de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(b.x(), b.z());

        // Neighbouring tile sharing the road
        de.uniks.stp25.settletp.util.HexGridUtil.Axial neighbour =
            de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial).get(edgeIdx);

        int nx = neighbour.q;
        int nz = neighbour.r;
        int ny = -nx - nz;

        String a = b.x() + "," + b.y() + "," + b.z();
        String bCoord = nx + "," + ny + "," + nz;

        if (a.compareTo(bCoord) > 0) {
            String tmp = a;
            a = bCoord;
            bCoord = tmp;
        }

        return a + "|" + bCoord;
    }

    // Added getter for currentPlayer property
    public ObjectProperty<Player> currentPlayerProperty() {
        return currentPlayer;
    }

    public String getGameId() {
        return gameId;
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

        vertexPositions.clear();
        roadPositions.clear();

        subscriber.dispose();
    }

    // New method to update the currentPlayer based on TokenProvider and players list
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
                player -> currentPlayer.set(player),
                () -> currentPlayer.set(null)
            );
    }

    // New method to set up listeners for currentPlayer updates
    private void setupCurrentPlayerUpdater() {
        // Listen to TokenProvider for changes in the logged-in user
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> updateCurrentPlayer());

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
    }

    /**
     * Returns a canonical identifier for a road specified by {@link
     * de.uniks.stp25.settletp.util.HexGridUtil.RoadKey}. Uses the same algorithm as {@link
     * #canonicalRoadKey(de.uniks.stp25.settletp.model.Building)} so that both helpers stay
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

        int nx = neighbour.q;
        int nz = neighbour.r;
        int ny = -nx - nz;

        String a = rk.x() + "," + rk.y() + "," + rk.z();
        String b = nx + "," + ny + "," + nz;

        if (a.compareTo(b) > 0) {
            String tmp = a;
            a = b;
            b = tmp;
        }
        return a + "|" + b;
    }
}
