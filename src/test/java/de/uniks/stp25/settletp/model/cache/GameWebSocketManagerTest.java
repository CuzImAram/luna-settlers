package de.uniks.stp25.settletp.model.cache;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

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
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.subjects.PublishSubject;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.testfx.framework.junit5.ApplicationExtension;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Comprehensive unit tests for {@link GameWebSocketManager}.
 * Tests all public and private methods using reflection for full coverage.
 */
@ExtendWith(ApplicationExtension.class)
class GameWebSocketManagerTest {

    private GameWebSocketManager manager;

    // Mocked dependencies
    private WebSocketBus webSocketBus;
    private UserService userService;
    private SoundService soundService;
    private Subscriber subscriber;
    private TokenProvider tokenProvider;
    private GameStatisticsCache statisticsCache;
    private GameResourceCache resourceCache;
    private GameBoardCache boardCache;

    // Observable collections for testing
    private ObservableList<Player> players;
    private ObservableMap<String, User> users;
    private ObservableList<Building> buildings;
    private ObservableList<ExpectedMove> expectedMoves;
    private ObservableList<Move> moves;
    private ObjectProperty<Move> currentMove;
    private ObjectProperty<State> state;
    private ObjectProperty<String> tradeOriginUserId;
    private ObjectProperty<Player> currentPlayer;

    // Test data
    private final String testGameId = "test-game-123";
    private User testUser;
    private Player testPlayer;

    @BeforeAll
    static void initJfx() {
        new JFXPanel();
    }

    @BeforeEach
    void setUp() throws Exception {
        manager = new GameWebSocketManager();

        // Setup mocks
        webSocketBus = mock(WebSocketBus.class);
        userService = mock(UserService.class);
        soundService = mock(SoundService.class);
        subscriber = mock(Subscriber.class);
        tokenProvider = mock(TokenProvider.class);
        statisticsCache = mock(GameStatisticsCache.class);
        resourceCache = mock(GameResourceCache.class);
        boardCache = mock(GameBoardCache.class);

        // Inject mocks via reflection
        injectField("webSocketBus", webSocketBus);
        injectField("userService", userService);
        injectField("soundService", soundService);
        injectField("subscriber", subscriber);
        injectField("tokenProvider", tokenProvider);
        injectField("statisticsCache", statisticsCache);
        injectField("resourceCache", resourceCache);
        injectField("boardCache", boardCache);

        // Setup observable collections
        players = FXCollections.observableArrayList();
        users = FXCollections.observableHashMap();
        buildings = FXCollections.observableArrayList();
        expectedMoves = FXCollections.observableArrayList();
        moves = FXCollections.observableArrayList();
        currentMove = new SimpleObjectProperty<>();
        state = new SimpleObjectProperty<>();
        tradeOriginUserId = new SimpleObjectProperty<>();
        currentPlayer = new SimpleObjectProperty<>();

        // Setup test data
        testUser = new User("user1", "TestUser", null, null, null, null);
        testPlayer = new Player(testGameId, "user1", "#FF0000", true, 10,
            Map.of(Resources.GRAIN, 5), Map.of(BuildingEnum.ROAD, 3),
            0, 0, false, false, new HashMap<>(), List.of(), 0);

        // Setup token provider mock
        when(tokenProvider.getCurrentUser()).thenReturn(testUser);

        // Setup default WebSocket observables
        setupDefaultWebSocketMocks();
    }

    private void injectField(String fieldName, Object value) throws Exception {
        Field field = GameWebSocketManager.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(manager, value);
    }

    private void setupDefaultWebSocketMocks() {
        when(webSocketBus.playerEvents(any())).thenReturn(PublishSubject.create());
        when(webSocketBus.userEvents(any())).thenReturn(PublishSubject.create());
        when(webSocketBus.buildingEvents(any())).thenReturn(PublishSubject.create());
        when(webSocketBus.mapEvents(any())).thenReturn(PublishSubject.create());
        when(webSocketBus.stateEvents(any())).thenReturn(PublishSubject.create());
        when(webSocketBus.moveEvents(any())).thenReturn(PublishSubject.create());
        when(userService.getUserById(anyString())).thenReturn(Observable.just(testUser));

    }

    @Test
    void testInitializeWebSocketConnections() throws Exception {
        // Act
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Assert - verify all collections are set
        Field gameIdField = GameWebSocketManager.class.getDeclaredField("gameId");
        gameIdField.setAccessible(true);
        assertThat((String) gameIdField.get(manager), equalTo(testGameId));

        Field playersField = GameWebSocketManager.class.getDeclaredField("players");
        playersField.setAccessible(true);
        assertThat((ObservableList<Player>) playersField.get(manager), equalTo(players));

        // Verify WebSocket setup methods were called
        verify(webSocketBus, atLeastOnce()).playerEvents(any());
        verify(webSocketBus, atLeastOnce()).userEvents(any());
        verify(webSocketBus, atLeastOnce()).buildingEvents(any());
        verify(webSocketBus, atLeastOnce()).mapEvents(any());
        verify(webSocketBus, atLeastOnce()).stateEvents(any());
        verify(webSocketBus, atLeastOnce()).moveEvents(any());
    }

    @Test
    void testSetupPlayerEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupPlayerEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify player events observable was requested
        verify(webSocketBus, atLeastOnce()).playerEvents(any());

    }

    @Test
    void testSetupUserEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupUserEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify user events observable was requested
        verify(webSocketBus, atLeastOnce()).userEvents(any());

    }

    @Test
    void testSetupBuildingEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupBuildingEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify building events observable was requested
        verify(webSocketBus, atLeastOnce()).buildingEvents(any());

    }

    @Test
    void testSetupMapEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupMapEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify map events observable was requested
        verify(webSocketBus, atLeastOnce()).mapEvents(any());

    }

    @Test
    void testSetupStateEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupStateEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify state events observable was requested
        verify(webSocketBus, atLeastOnce()).stateEvents(any());

    }

    @Test
    void testSetupMoveEvents() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("setupMoveEvents");
        method.setAccessible(true);
        method.invoke(manager);

        // Verify move events observable was requested
        verify(webSocketBus, atLeastOnce()).moveEvents(any());

    }

    @Test
    void testHandleBuildingCreated_newBuilding() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        Building newBuilding = new Building(1, 2, 3, "building1", 0, BuildingEnum.SETTLEMENT, testGameId, "user1");

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleBuildingCreated", Building.class);
        method.setAccessible(true);
        method.invoke(manager, newBuilding);

        // Assert - building should be added
        assertThat(buildings, hasSize(1));
        assertThat(buildings.get(0), equalTo(newBuilding));
    }

    @Test
    void testHandleBuildingCreated_duplicateBuilding() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        Building existingBuilding = new Building(1, 2, 3, "building1", 0, BuildingEnum.SETTLEMENT, testGameId, "user1");
        Building duplicateBuilding = new Building(1, 2, 3, "building2", 0, BuildingEnum.SETTLEMENT, testGameId, "user1");

        buildings.add(existingBuilding);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleBuildingCreated", Building.class);
        method.setAccessible(true);
        method.invoke(manager, duplicateBuilding);

        // Assert - should have only one building (duplicate removed)
        assertThat(buildings, hasSize(1));
        assertThat(buildings.get(0), equalTo(duplicateBuilding));
    }

    @Test
    void testHandleBuildingCreated_roadDeduplication() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        Building existingRoad = new Building(1, 2, 3, "road1", 3, BuildingEnum.ROAD, testGameId, "user1");
        Building duplicateRoad = new Building(1, 2, 3, "road2", 7, BuildingEnum.ROAD, testGameId, "user1");

        buildings.add(existingRoad);

        // Mock the canonical road key method
        mockStatic(GameBoardCache.class);
        when(GameBoardCache.canonicalRoadKey(existingRoad)).thenReturn("canonical-key");
        when(GameBoardCache.canonicalRoadKey(duplicateRoad)).thenReturn("canonical-key");

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleBuildingCreated", Building.class);
        method.setAccessible(true);
        method.invoke(manager, duplicateRoad);

        // Assert - should deduplicate roads with same canonical key
        assertThat(buildings, hasSize(1));
    }

    @Test
    void testHandleBuildingUpdated() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        Building originalBuilding = new Building(1, 2, 3, "building1", 0, BuildingEnum.SETTLEMENT, testGameId, "user1");
        Building updatedBuilding = new Building(4, 5, 6, "building1", 0, BuildingEnum.CITY, testGameId, "user1");

        buildings.add(originalBuilding);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleBuildingUpdated", Building.class);
        method.setAccessible(true);
        method.invoke(manager, updatedBuilding);

        // Assert - original should be replaced with updated
        assertThat(buildings, hasSize(1));
        assertThat(buildings.get(0), equalTo(updatedBuilding));
        assertThat(buildings.get(0).type(), equalTo(BuildingEnum.CITY));
    }

    @Test
    void testHandleBuildingDeleted() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        Building buildingToDelete = new Building(1, 2, 3, "building1", 0, BuildingEnum.SETTLEMENT, testGameId, "user1");
        Building otherBuilding = new Building(4, 5, 6, "building2", 0, BuildingEnum.ROAD, testGameId, "user2");

        buildings.addAll(List.of(buildingToDelete, otherBuilding));

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleBuildingDeleted", Building.class);
        method.setAccessible(true);
        method.invoke(manager, buildingToDelete);

        // Assert - only the specified building should be removed
        assertThat(buildings, hasSize(1));
        assertThat(buildings.get(0), equalTo(otherBuilding));
    }

    @Test
    void testHandleMoveAdded_rollAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor: _id, createdAt, gameId, userId, action, roll, building, rob, resources, partner, developmentCard
        Move rollMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "roll", 7, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, rollMove);

        // Assert
        assertThat(currentMove.get(), equalTo(rollMove));
        assertThat(moves, hasSize(1));
        verify(statisticsCache).recordDiceRoll(7);
        verify(statisticsCache).updateVictoryCardCount(testPlayer);
    }

    @Test
    void testHandleMoveAdded_buildAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        Map<Resources, Integer> tradeResources = Map.of(Resources.GRAIN, -2, Resources.WOOL, 1);

        // Fixed Move constructor: _id, createdAt, gameId, userId, action, roll, building, rob, resources, partner, developmentCard
        Move buildMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "build", 0, "building1", null,
            tradeResources, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, buildMove);

        // Assert
        assertThat(currentMove.get(), equalTo(buildMove));
        verify(resourceCache).setCurrentTradeOffer(tradeResources);
        verify(soundService).playSoundEffect(SoundEnum.PLACEMENT_SOUND);
    }

    @Test
    void testHandleMoveAdded_knightAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move knightMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "knight", 0, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, knightMove);

        // Assert
        verify(statisticsCache).incrementDevelopmentCardsPlayed();
    }

    @Test
    void testHandleMoveAdded_monopolyAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move monopolyMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "monopoly", 0, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, monopolyMove);

        // Assert
        verify(statisticsCache).incrementDevelopmentCardsPlayed();
    }

    @Test
    void testHandleMoveAdded_yearOfPlentyAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move yopMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "year-of-plenty", 0, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, yopMove);

        // Assert
        verify(statisticsCache).incrementDevelopmentCardsPlayed();
    }

    @Test
    void testHandleMoveAdded_roadBuildingAction() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move roadBuildingMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "road-building", 0, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, roadBuildingMove);

        // Assert
        verify(statisticsCache).incrementDevelopmentCardsPlayed();
    }

    @Test
    void testHandleMoveAdded_foundingSettlement1() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move foundingMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "founding-settlement-1", 0, "building1", null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, foundingMove);

        // Assert
        verify(soundService).playSoundEffect(SoundEnum.PLACEMENT_SOUND);
    }

    @Test
    void testHandleMoveAdded_foundingRoll() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);
        moves.add(new Move("existing", "2025-01-01T12:00:00Z", testGameId, "user1", "build", 0, null, null,
            null, null, null));

        // Fixed Move constructor
        Move foundingRollMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "founding-roll", 7, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, foundingRollMove);

        // Assert - founding-roll should not be added to moves list when moves is not empty
        assertThat(moves, hasSize(1)); // Only the existing move
        assertThat(currentMove.get(), equalTo(foundingRollMove));
    }

    @Test
    void testHandleMoveAdded_foundingRollEmptyMoves() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);
        currentPlayer.set(testPlayer);

        // Fixed Move constructor
        Move foundingRollMove = new Move("move1", "2025-01-01T12:00:00Z", testGameId, "user1", "founding-roll", 7, null, null,
            null, null, null);

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("handleMoveAdded", Move.class);
        method.setAccessible(true);
        method.invoke(manager, foundingRollMove);

        // Assert - founding-roll should be added when moves list is empty
        assertThat(moves, hasSize(1));
        assertThat(moves.get(0), equalTo(foundingRollMove));
    }

    @Test
    void testFetchAndCacheUser_success() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        User fetchedUser = new User("user2", "FetchedUser", null, null, null, null);
        when(userService.getUserById("user2")).thenReturn(Observable.just(fetchedUser));

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("fetchAndCacheUser", String.class);
        method.setAccessible(true);
        method.invoke(manager, "user2");

        // Assert
        verify(userService).getUserById("user2");
        assertThat(users.get("user2"), equalTo(fetchedUser));
    }

    @Test
    void testFetchAndCacheUser_error() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        when(userService.getUserById("user2")).thenReturn(Observable.error(new RuntimeException("User not found")));

        // Access private method
        Method method = GameWebSocketManager.class.getDeclaredMethod("fetchAndCacheUser", String.class);
        method.setAccessible(true);
        method.invoke(manager, "user2");

        // Assert - should handle error gracefully
        verify(userService).getUserById("user2");
        assertThat(users.containsKey("user2"), is(false));
    }

    @Test
    void testDispose() {
        // Act
        manager.dispose();

        // Assert
        verify(subscriber).dispose();
    }

    @Test
    void testDispose_withGameId() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Act
        manager.dispose();

        // Assert
        verify(subscriber).dispose();
    }

    @Test
    void testGameIdFieldAccess() throws Exception {
        // Setup
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Access private field via reflection
        Field gameIdField = GameWebSocketManager.class.getDeclaredField("gameId");
        gameIdField.setAccessible(true);
        String retrievedGameId = (String) gameIdField.get(manager);

        // Assert
        assertThat(retrievedGameId, equalTo(testGameId));
    }

    @Test
    void testAllPrivateFieldsInitialization() throws Exception {
        // Act
        manager.initializeWebSocketConnections(testGameId, players, users, buildings,
            expectedMoves, moves, currentMove, state, tradeOriginUserId, currentPlayer);

        // Assert all private fields are set correctly via reflection
        assertPrivateField("gameId", testGameId);
        assertPrivateField("players", players);
        assertPrivateField("users", users);
        assertPrivateField("buildings", buildings);
        assertPrivateField("expectedMoves", expectedMoves);
        assertPrivateField("moves", moves);
        assertPrivateField("currentMove", currentMove);
        assertPrivateField("state", state);
        assertPrivateField("tradeOriginUserId", tradeOriginUserId);
        assertPrivateField("currentPlayer", currentPlayer);
    }

    // Helper methods
    private void assertPrivateField(String fieldName, Object expectedValue) throws Exception {
        Field field = GameWebSocketManager.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        Object actualValue = field.get(manager);
        assertThat(actualValue, equalTo(expectedValue));
    }

    private org.mockito.MockedStatic<GameBoardCache> mockStatic(Class<GameBoardCache> clazz) {
        return org.mockito.Mockito.mockStatic(clazz);
    }
}
