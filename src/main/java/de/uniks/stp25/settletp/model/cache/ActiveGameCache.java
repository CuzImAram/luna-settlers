package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider; // Added import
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

    public ObservableMap<String, User> getUsers() {
        return users;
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
}
