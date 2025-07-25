package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.property.ObjectProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;

import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

/**
 * Manages all WebSocket event subscriptions and real-time updates for the active game.
 */
@Singleton
public class GameWebSocketManager {

    private static final AppLogger logger = AppLogger.of(GameWebSocketManager.class);

    @Inject
    WebSocketBus webSocketBus;
    @Inject
    UserService userService;
    @Inject
    SoundService soundService;
    @Inject
    Subscriber subscriber;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    GameStatisticsCache statisticsCache;
    @Inject
    GameResourceCache resourceCache;
    @Inject
    GameBoardCache boardCache;

    private String gameId;

    // References to collections that need to be updated
    private ObservableList<Player> players;
    private ObservableMap<String, User> users;
    private ObservableList<Building> buildings;
    private ObservableList<ExpectedMove> expectedMoves;
    private ObservableList<Move> moves;
    private ObjectProperty<Move> currentMove;
    private ObjectProperty<State> state;
    private ObjectProperty<String> tradeOriginUserId;
    private ObjectProperty<Player> currentPlayer;

    @Inject
    public GameWebSocketManager() {
    }

    /**
     * Initializes WebSocket connections and sets up all event subscriptions.
     */
    public void initializeWebSocketConnections(String gameId,
                                               ObservableList<Player> players,
                                               ObservableMap<String, User> users,
                                               ObservableList<Building> buildings,
                                               ObservableList<ExpectedMove> expectedMoves,
                                               ObservableList<Move> moves,
                                               ObjectProperty<Move> currentMove,
                                               ObjectProperty<State> state,
                                               ObjectProperty<String> tradeOriginUserId,
                                               ObjectProperty<Player> currentPlayer) {
        this.gameId = gameId;
        this.players = players;
        this.users = users;
        this.buildings = buildings;
        this.expectedMoves = expectedMoves;
        this.moves = moves;
        this.currentMove = currentMove;
        this.state = state;
        this.tradeOriginUserId = tradeOriginUserId;
        this.currentPlayer = currentPlayer;

        setupPlayerEvents();
        setupUserEvents();
        setupBuildingEvents();
        setupMapEvents();
        setupStateEvents();
        setupMoveEvents();

        logger.info("WS", "Initialized WebSocket connections for game: {}", gameId);
    }

    private void setupPlayerEvents() {
        subscriber.subscribe(
            subscribeEvent(
                webSocketBus.playerEvents(
                    playerEvent -> playerEvent.data() != null
                        && playerEvent.data().gameId().equals(gameId)
                ),
                playerEvt -> logger.info("WS", "Player event: {}", playerEvt.event()),
                addEvt -> {
                    Player p = addEvt.data();
                    if (players.stream().noneMatch(existing -> existing.userId().equals(p.userId()))) {
                        players.add(p);
                        fetchAndCacheUser(p.userId());
                    }
                },
                updateEvt -> {
                    Player p = updateEvt.data();
                    Player oldPlayer = players.stream()
                        .filter(existing -> existing.userId().equals(p.userId()))
                        .findFirst()
                        .orElse(null);

                    if (p.userId().equals(tokenProvider.getCurrentUser()._id()) && oldPlayer != null) {
                        statisticsCache.updateResourceStatistics(oldPlayer, p);
                    }

                    players.removeIf(existing -> existing.userId().equals(p.userId()));
                    players.add(p);
                },
                removeEvt -> {
                    players.removeIf(existing -> existing.userId().equals(removeEvt.data().userId()));
                },
                error -> logger.error("WS", "Player WebSocket error", error)
            )
        );
    }

    private void setupUserEvents() {
        subscriber.subscribe(
            subscribeEvent(
                webSocketBus.userEvents(
                    userEvent -> userEvent.data() != null
                        && players.stream().anyMatch(p -> p.userId().equals(userEvent.data()._id()))
                ),
                userEvt -> logger.info("WS", "User event: {}", userEvt.event()),
                addEvt -> users.put(addEvt.data()._id(), addEvt.data()),
                updateEvt -> {
                    users.remove(updateEvt.data()._id());
                    users.put(updateEvt.data()._id(), updateEvt.data());
                },
                removeEvt -> users.remove(removeEvt.data()._id()),
                error -> logger.error("WS", "User WebSocket error", error)
            )
        );
    }

    private void setupBuildingEvents() {
        subscriber.subscribe(
            webSocketBus.buildingEvents(
                    buildingEvent -> buildingEvent.data() != null &&
                        buildingEvent.event().contains(gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    buildingEvent -> {
                        logger.info("WS", "Building event: {}", buildingEvent.event());

                        if (buildingEvent.event().endsWith("created")) {
                            handleBuildingCreated(buildingEvent.data());
                        } else if (buildingEvent.event().endsWith("updated")) {
                            handleBuildingUpdated(buildingEvent.data());
                        } else if (buildingEvent.event().endsWith("deleted")) {
                            handleBuildingDeleted(buildingEvent.data());
                        }
                    }
                )
        );
    }

    private void setupMapEvents() {
        subscriber.subscribe(
            webSocketBus.mapEvents(
                    mapEvent -> mapEvent.data() != null &&
                        mapEvent.data().gameId().equals(gameId))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    mapEvent -> {
                        logger.info("WS", "Map event: {}", mapEvent.event());

                        if (mapEvent.event().endsWith("updated")) {
                            boardCache.updateMap(mapEvent.data());
                        } else if (mapEvent.event().endsWith("deleted")) {
                            boardCache.updateMap(null);
                        }
                    },
                    throwable -> logger.error("WS", "Map WebSocket error", throwable)
                )
        );
    }

    private void setupStateEvents() {
        subscriber.subscribe(
            webSocketBus.stateEvents(
                    stateEvent -> stateEvent.data() != null &&
                        stateEvent.data().gameId().equals(gameId) &&
                        stateEvent.data().expectedMoves() != null
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    stateEvent -> {
                        logger.info("WS", "State event: {}", stateEvent.event());
                        state.set(stateEvent.data());
                        expectedMoves.clear();
                        expectedMoves.addAll(stateEvent.data().expectedMoves());

                        // Update robber position if available
                        if (stateEvent.data().robber() != null) {
                            boardCache.setLastRob(stateEvent.data().robber());
                        }
                    },
                    throwable -> logger.error("WS", "State WebSocket error", throwable)
                )
        );
    }

    private void setupMoveEvents() {
        subscriber.subscribe(
            subscribeEvent(
                webSocketBus.moveEvents(
                    moveEvent -> moveEvent.data() != null &&
                        moveEvent.event().contains(gameId)
                ),
                moveEvent -> logger.info("WS", "Move event: {}", moveEvent.event()),
                addEvt -> handleMoveAdded(addEvt.data()),
                updateEvt -> {
                    moves.removeIf(existing -> java.util.Objects.equals(
                        existing._id(), updateEvt.data()._id()));
                    moves.add(updateEvt.data());
                },
                removeEvt -> moves.removeIf(
                    existing -> java.util.Objects.equals(
                        existing._id(), removeEvt.data()._id())),
                error -> logger.error("WS", "Move WebSocket error", error)
            )
        );
    }

    private void handleBuildingCreated(Building building) {
        // Remove duplicates and add new building
        buildings.removeIf(existing -> {
            boolean identical = existing.x() == building.x()
                && existing.y() == building.y()
                && existing.z() == building.z()
                && existing.side() == building.side()
                && existing.type() == building.type();

            if (identical) {
                return true;
            }

            // Handle road deduplication
            if (existing.type() == BuildingEnum.ROAD && building.type() == BuildingEnum.ROAD) {
                String canonicalExisting = GameBoardCache.canonicalRoadKey(existing);
                String canonicalIncoming = GameBoardCache.canonicalRoadKey(building);
                return canonicalExisting.equals(canonicalIncoming);
            }

            return false;
        });

        buildings.add(building);
    }

    private void handleBuildingUpdated(Building building) {
        buildings.removeIf(existing -> java.util.Objects.equals(
            existing._id(), building._id()));
        buildings.add(building);
    }

    private void handleBuildingDeleted(Building building) {
        buildings.removeIf(existing -> java.util.Objects.equals(
            existing._id(), building._id()));
    }

    private void handleMoveAdded(Move move) {
        currentMove.set(move);

        // Add to moves list if not a founding-roll or offer
        if (!(move.action().equals("founding-roll") || move.action().equals("offer"))
            || moves.isEmpty()) {
            moves.add(move);
        }

        // Update statistics
        if (move.action().equals("roll")) {
            statisticsCache.recordDiceRoll(move.roll());
        }

        // Track development cards
        if (move.action().equals("knight") || move.action().equals("monopoly") ||
            move.action().equals("year-of-plenty") || move.action().equals("road-building")) {
            statisticsCache.incrementDevelopmentCardsPlayed();
        }

        // Update victory card count
        statisticsCache.updateVictoryCardCount(currentPlayer.get());

        // Handle trade offers
        if (move.action().equals("build") && move.resources() != null) {
            resourceCache.setCurrentTradeOffer(move.resources());
        } else if (move.action().equals("offer")) {
            resourceCache.setTradePartnerOffer(Resources.invert(move.resources()));
        } else if (!move.action().equals("offer")) {
            resourceCache.setCurrentTradeOffer(null);
            tradeOriginUserId.set(move.userId());
        }

        // Play sound effects for building actions
        if ((move.action().equals("build") ||
             move.action().equals("founding-settlement-1") ||
             move.action().equals("founding-settlement-2") ||
             move.action().equals("founding-road-1") ||
             move.action().equals("founding-road-2")) &&
            move.building() != null) {
            soundService.playSoundEffect(SoundEnum.PLACEMENT_SOUND);
        }
    }

    private void fetchAndCacheUser(String userId) {
        try {
            User fetched = userService.getUserById(userId).blockingFirst();
            if (fetched != null) {
                users.put(userId, fetched);
            } else {
                logger.warn("WS", "Fetched user for id {} is null", userId);
            }
        } catch (Exception e) {
            logger.error("WS", "Error fetching user {} for new player", userId, e);
        }
    }

    /**
     * Disposes of all WebSocket subscriptions.
     */
    public void dispose() {
        subscriber.dispose();
        logger.info("WS", "Disposed WebSocket connections for game: {}", gameId);
    }
}
