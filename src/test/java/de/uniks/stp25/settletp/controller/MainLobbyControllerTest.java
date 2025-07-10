package de.uniks.stp25.settletp.controller;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_3;
import static de.uniks.stp25.settletp.controller.TestConstants.GROUP_1;
import static de.uniks.stp25.settletp.controller.TestConstants.NEW_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.PENDING;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.ChatUserComponent;
import de.uniks.stp25.settletp.controller.menu.components.CreateGameComponent;
import de.uniks.stp25.settletp.controller.menu.components.FriendListComponent;
import de.uniks.stp25.settletp.controller.menu.components.JoinGameComponent;
import de.uniks.stp25.settletp.mocking.MockingUtil;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import io.reactivex.rxjava3.core.Observable;
import de.uniks.stp25.settletp.services.SoundService;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.*;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.testfx.matcher.base.NodeMatchers;
import static org.testfx.api.FxAssert.verifyThat;


@ExtendWith(MockitoExtension.class)
public class MainLobbyControllerTest extends ControllerTest {

    protected MainLobbyController mainLobbyController;

    public Subject<Event<Game>> gamesSubject = BehaviorSubject.create();
    public Subject<Event<User>> usersSubject = BehaviorSubject.create();
    public Subject<Event<Friend>> friendsSubject = BehaviorSubject.create();
    public Subject<Event<Message>> groupMessageSubject = BehaviorSubject.create();
    public Subject<Event<User>> ownUserSubject = BehaviorSubject.create();

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.mainLobbyController = testComponent.mainLobbyController().get();
        // -----------------------------------------------------------------------------------------

        // -----------------------------------------------------------------------------------------
        // WebSocketBus mocks for event streams
        doReturn(gamesSubject)
            .when(testComponent.webSocketBus())
            .gameEvents(any());
        doReturn(usersSubject)
            .when(testComponent.webSocketBus())
            .userEvents(any());
        doReturn(friendsSubject)
            .when(testComponent.webSocketBus())
            .friendEvents(any());
        doReturn(groupMessageSubject)
            .when(testComponent.webSocketBus())
            .messageEvents(any());

        // ---------------------------------------------------------------------------------------------

        // --- Start of Reflection Injection for GameMembersService ---
        try {
            // Get the real GameMembersService instance
            de.uniks.stp25.settletp.services.rest.GameMembersService realGameMembersService = testComponent.gameMembersService();
            // Get the mocked GameMembersRepository instance
            de.uniks.stp25.settletp.network.repositories.GameMembersRepository mockedGameMembersRepository = testComponent.gameMembersRepository();

            // Use reflection to get the private field
            java.lang.reflect.Field repoField = de.uniks.stp25.settletp.services.rest.GameMembersService.class.getDeclaredField("gameMembersRepository");
            repoField.setAccessible(true); // Make it accessible

            // Inject the mocked repository into the real service instance
            repoField.set(realGameMembersService, mockedGameMembersRepository);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            // Handle reflection errors, e.g., log them or rethrow as a test failure
            System.err.println("Reflection injection failed: " + e.getMessage());
            throw new RuntimeException("Failed to inject mock repository into service", e);
        }
        // --- End of Reflection Injection ---

        // --- Start of Reflection Injection for GameService ---
        try {
            // Get the real GameService instance
            de.uniks.stp25.settletp.services.rest.GameService realGameService = testComponent.gamesService();
            // Get the mocked GamesRepository instance
            de.uniks.stp25.settletp.network.repositories.GamesRepository mockedGamesRepository = testComponent.gamesRepository();

            // Use reflection to get the private field
            java.lang.reflect.Field repoField = de.uniks.stp25.settletp.services.rest.GameService.class.getDeclaredField("gamesRepository");
            repoField.setAccessible(true); // Make it accessible

            // Inject the mocked repository into the real service instance
            repoField.set(realGameService, mockedGamesRepository);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            // Handle reflection errors, e.g., log them or rethrow as a test failure
            System.err.println("Reflection injection for GameService failed: " + e.getMessage());
            throw new RuntimeException("Failed to inject mock repository into GameService", e);
        }
        // --- End of Reflection Injection ---

        stage.setMaxWidth(900);
        stage.setMaxHeight(600);
        app.show(mainLobbyController);
        waitForFxEvents();
    }


    @Test
    public void test() {
        assertEquals("Luna Settlers", stage.getTitle());
    }

    @Test
    public void testWelcomeLabel() {
        // welcome label should show current user's name
        String expected = "Welcome, " + OWN_USER.name();
        assertEquals(expected, mainLobbyController.welcomeLabel.getText());
    }

    @Test
    public void testInitialPlayers() {
        // With two users stubbed (OWN_USER, USER_2 and NEW_USER) the players list should contain all of
        // them. The current user is not filtered out by the controller logic – therefore a size
        // of 3 is expected.
        assertEquals(3, mainLobbyController.playersListView.getItems().size());
    }

    @Test
    public void testInitialGames() {
        // GAME_1 should be visible
        assertEquals(1, mainLobbyController.openGamesListView.getItems().size());
    }

    @Test
    public void testGameCreatedAndDeleted() throws Exception {
        // reset list initially
        interact(() -> mainLobbyController.gamesList.clear());
        waitForFxEvents();
        // simulate game created event
        assertEquals(0, mainLobbyController.openGamesListView.getItems().size());
        Event<Game> createEvent = new Event<>("games.created", TestConstants.GAME_1);
        Platform.runLater(() -> gamesSubject.onNext(createEvent));
        waitForFxEvents();
        assertEquals(1, mainLobbyController.openGamesListView.getItems().size());
        // simulate game deleted event
        Event<Game> deleteEvent = new Event<>("games.deleted", TestConstants.GAME_1);
        Platform.runLater(() -> gamesSubject.onNext(deleteEvent));
        waitForFxEvents();
        assertEquals(0, mainLobbyController.openGamesListView.getItems().size());
    }

    @Test
    public void testGamesSortedByStatus() {
        // reset list initially
        interact(() -> mainLobbyController.gamesList.clear());
        waitForFxEvents();
        // see if two games get sorted into their respected lists
        assertEquals(0, mainLobbyController.openGamesListView.getItems().size());
        assertEquals(0, mainLobbyController.runningGamesListView.getItems().size());

        Event<Game> createEventOne = new Event<>("games.created", TestConstants.GAME_1);
        Event<Game> createEventTwo = new Event<>("games.created", TestConstants.GAME_2);
        Event<Game> createEventThree = new Event<>("games.created", TestConstants.GAME_3);

        Platform.runLater(() -> gamesSubject.onNext(createEventOne));
        Platform.runLater(() -> gamesSubject.onNext(createEventTwo));
        Platform.runLater(() -> gamesSubject.onNext(createEventThree));
        waitForFxEvents();

        assertEquals(1, mainLobbyController.openGamesListView.getItems().size());
        assertEquals(1, mainLobbyController.runningGamesListView.getItems().size());

        //also looks up if the latest game is the first in the ListView
        assertEquals(GAME_1, mainLobbyController.openGamesListView.getItems().getLast());
        assertEquals(GAME_3, mainLobbyController.openGamesListView.getItems().getFirst());
    }

    @Test
    public void testRenderPlayersRefresh() throws Exception {
        // override users stub to one offline and one online
        User offline = new User("4", "offlineUser", "offline", "0", "0", null);
        User online = new User("3", "onlineUser", "online", "0", "0", null);

        // Replace the current in-memory user list with the freshly stubbed data so that
        // renderPlayers() works with the expected dataset.
        Platform.runLater(() -> {
            mainLobbyController.users.clear();
            mainLobbyController.users.addAll(List.of(OWN_USER, offline, online));
        });
        waitForFxEvents();
        Platform.runLater(() -> mainLobbyController.renderPlayers());
        waitForFxEvents();
        assertEquals(3, mainLobbyController.playersListView.getItems().size());
        // Sorted list should put the online user first
        User first = mainLobbyController.playersListView.getItems().get(0);
        assertEquals("onlineUser", first.name());
        assertEquals("online", first.status());
    }

    @Test
    public void testToggleMute() throws Exception {
        SoundService realSoundService = new SoundService();
        // make sure users list populated
        // ensure users list contains potential search target
        Platform.runLater(() -> {
            mainLobbyController.users.clear();
            mainLobbyController.users.addAll(List.of(OWN_USER, USER_2));
        });
        waitForFxEvents();
        Platform.runLater(() -> {
            mainLobbyController.users.clear();
            mainLobbyController.users.addAll(List.of(OWN_USER, USER_2));
        });
        waitForFxEvents();
        Platform.runLater(() -> {
            mainLobbyController.soundService = realSoundService;
            clickOn("#toggleSoundButton");
        });
        waitForFxEvents();
        assertTrue(realSoundService.isMuted());
        assertTrue(mainLobbyController.toggleSoundButton.isSelected());
    }

    @Test
    public void testHandleLogoutButton() throws Exception {
        Platform.runLater(() -> mainLobbyController.handleLogoutButton());
        waitForFxEvents();
        verify(app).show("/login/login");
    }

    @Test
    public void testHandleCreateGameButton() throws Exception {
        int initial = mainLobbyController.overlayPane.getChildren().size();
        Platform.runLater(() -> mainLobbyController.handleCreateGameButton());
        waitForFxEvents();
        assertEquals(initial + 1, mainLobbyController.overlayPane.getChildren().size());
        Node comp = mainLobbyController.overlayPane.getChildren().get(initial);
        assertTrue(comp instanceof CreateGameComponent);
    }

    @Test
    public void testBurgerMenuToggle() throws Exception {
        // locate burger menu component in overlayPane
        BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof BurgerMenuComponent)
            .map(c -> (BurgerMenuComponent) c)
            .findAny().orElseThrow();
        // toggles visibility and managed state on button clicks
        boolean initialVis = burger.isVisible();
        // toggle menu via button
        Platform.runLater(burger.menuButton::fire);
        waitForFxEvents();
        assertEquals(!initialVis, burger.isVisible());
    }

    @Test
    public void testFriendListCloseMenu() throws Exception {
        // Open friend list menu first
        Platform.runLater(() -> {
            BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.friendListButton.fire();
        });
        waitForFxEvents();
        FriendListComponent flc = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof FriendListComponent)
            .map(c -> (FriendListComponent) c)
            .reduce((first, second) -> second)
            .orElseThrow();
        Button close = (Button) flc.lookup("#backButton");
        // Close action should be wired
        assertNotNull(close.getOnAction());
    }

    @Test
    public void testFriendListPendingToAccepted() throws Exception {
        // ensure users list has these users for friend list component
        Platform.runLater(() -> {
            mainLobbyController.users.clear();
            mainLobbyController.users.addAll(List.of(OWN_USER, USER_2));
        });
        waitForFxEvents();
        Platform.runLater(() -> {
            BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.friendListButton.fire();
        });
        waitForFxEvents();
        FriendListComponent flc = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof FriendListComponent)
            .map(c -> (FriendListComponent) c)
            .reduce((first, second) -> second)
            .orElseThrow();
        // pending request present
        assertTrue(flc.pendingRequests.getItems().stream()
            .anyMatch(u -> u._id().equals(USER_2._id())));
        // Simulate WS update event: accepted
        Friend accepted = new Friend(
            PENDING.createdAt(), PENDING.updatedAt(), PENDING._id(),
            PENDING.from(), PENDING.to(), "accepted"
        );
        friendsSubject.onNext(new Event<>(
            "users." + OWN_USER._id() + ".friends.updated", accepted
        ));
        waitForFxEvents();
        // now no pending, but in friends list
        assertFalse(flc.pendingRequests.getItems().stream()
            .anyMatch(u -> u._id().equals(USER_2._id())));
        assertTrue(flc.friendsList.getItems().stream()
            .anyMatch(u -> u._id().equals(USER_2._id())));
    }

    @Test
    public void testFriendListSearchFiltering() throws Exception {
        Platform.runLater(() -> {
            BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.friendListButton.fire();
        });
        waitForFxEvents();
        FriendListComponent flc = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof FriendListComponent)
            .map(c -> (FriendListComponent) c)
            .reduce((first, second) -> second)
            .orElseThrow();
        // ensure at least one non-friend present
        assertTrue(flc.addableListView.getItems().size() >= 1);
        TextField search = (TextField) flc.lookup("#searchField");
        Button searchBtn = (Button) flc.lookup("#searchButton");
        interact(() -> search.setText("nomatch"));
        interact(searchBtn::fire);
        waitForFxEvents();
        assertTrue(flc.addableListView.getItems().isEmpty());
        interact(() -> search.setText(NEW_USER.name()));
        interact(searchBtn::fire);
        waitForFxEvents();
        assertTrue(flc.addableListView.getItems().stream()
            .anyMatch(u -> u.name().equals(NEW_USER.name())));
    }

    @Test
    public void testSearchGame() {
        // ensure there's a game to find
        interact(() -> mainLobbyController.gamesList.add(GAME_1));
        waitForFxEvents();

        // click search icon
        clickOn("#searchButton");
        waitForFxEvents();

        verifyThat("#searchField", NodeMatchers.isVisible());

        // search for the game
        TextField searchField = lookup("#searchField").query();
        interact(() -> searchField.setText("Game 1"));
        waitForFxEvents();

        // check if the game is in the list
        assertEquals(GAME_1.name(), mainLobbyController.openGamesListView.getItems().getFirst().name());

        // search for something that doesn't exist
        interact(() -> searchField.setText("nonexistent game"));
        waitForFxEvents();

        // clear search
        interact(() -> searchField.setText(""));
        waitForFxEvents();

        // toggle search off
        clickOn("#searchButton");
        waitForFxEvents();
    }

    @Test
    public void testBurgerMenuFriendListRendering() throws Exception {
        // locate burger menu component
        BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof BurgerMenuComponent)
            .map(c -> (BurgerMenuComponent) c)
            .findAny().orElseThrow();
        // ensure MainLobby shared users list contains the relevant users
        Platform.runLater(() -> {
            mainLobbyController.users.clear();
            mainLobbyController.users.addAll(List.of(OWN_USER, USER_2));
        });
        waitForFxEvents();
        // render and prepare friend list, then show it
        Platform.runLater(() -> {
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.friendListButton.fire();
        });
        waitForFxEvents();
        // find FriendListComponent in overlayPane
        FriendListComponent flc = mainLobbyController.overlayPane.getChildren().stream()
            .filter(c -> c instanceof FriendListComponent)
            .map(c -> (FriendListComponent) c)
            .findAny().orElseThrow();
        // pending 1, accepted has one entry (USER_2)
        assertEquals(1, flc.pendingRequests.getItems().size());
        // friendsList should include the accepted friend
        assertTrue(flc.friendsList.getItems().stream()
            .anyMatch(u -> u.name().equals(USER_2.name())));
        // addableListView should show other users (may be empty if none)
    }

    @Test
    public void testConnectPlayersToWS_UserCreated() throws Exception {
        int initial = mainLobbyController.playersListView.getItems().size();
        User newUser = new User("3", "new user", "online", "0", "0", null);
        Event<User> evt = new Event<>("users.created", newUser);
        Platform.runLater(() -> usersSubject.onNext(evt));
        waitForFxEvents();
        assertEquals(initial + 1, mainLobbyController.playersListView.getItems().size());
        // new user should now be first in sorted list because they are online
        User first = mainLobbyController.playersListView.getItems().get(0);
        assertEquals("new user", first.name());
    }

    @Test
    public void testConnectPlayersToWS_UserUpdated() throws Exception {
        // simulate status change of USER_2 to online
        User updated = new User(USER_2._id(), USER_2.name(), "online", USER_2.createdAt(),
            USER_2.updatedAt(), null);
        Event<User> evt = new Event<>("users.updated", updated);
        Platform.runLater(() -> usersSubject.onNext(evt));
        waitForFxEvents();
        // The number of displayed players does not change – still three users are present
        assertEquals(3, mainLobbyController.playersListView.getItems().size());
        User first = mainLobbyController.playersListView.getItems().get(0);
        assertEquals(USER_2._id(), first._id());
    }

    @Test
    public void testConnectGamesToWS_GameUpdated() throws Exception {
        // create then update event
        Event<Game> createEvt = new Event<>("games.created", TestConstants.GAME_1);
        Platform.runLater(() -> gamesSubject.onNext(createEvt));
        waitForFxEvents();
        assertEquals(1, mainLobbyController.openGamesListView.getChildrenUnmodifiable().size());
        Game updatedGame = new Game(
            TestConstants.GAME_1.createdAt(), TestConstants.GAME_1.updatedAt(),
            TestConstants.GAME_1._id(), "newgame", TestConstants.GAME_1.owner(),
            TestConstants.GAME_1.members(),
            false, null);
        Event<Game> updateEvt = new Event<>("games.updated", updatedGame);
        Platform.runLater(() -> gamesSubject.onNext(updateEvt));
        waitForFxEvents();
        assertEquals(1, mainLobbyController.openGamesListView.getItems().size());
        Game firstGame = mainLobbyController.openGamesListView.getItems().get(0);
        assertEquals("newgame", firstGame.name());
    }

    @Test
    public void testCreateGameComponent_CancelAndCreate() {
        // --- Start of Reflection Injection for GameService ---
        try {
            // Get the real GameService instance
            de.uniks.stp25.settletp.services.rest.GameService realGameService = testComponent.gamesService();
            // Get the mocked GamesRepository instance
            de.uniks.stp25.settletp.network.repositories.GamesRepository mockedGamesRepository = testComponent.gamesRepository();

            // Use reflection to get the private field
            java.lang.reflect.Field repoField = de.uniks.stp25.settletp.services.rest.GameService.class.getDeclaredField("gamesRepository");
            repoField.setAccessible(true); // Make it accessible

            // Inject the mocked repository into the real service instance
            repoField.set(realGameService, mockedGamesRepository);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            // Handle reflection errors, e.g., log them or rethrow as a test failure
            System.err.println("Reflection injection for GameService failed: " + e.getMessage());
            throw new RuntimeException("Failed to inject mock repository into GameService", e);
        }
        // --- End of Reflection Injection ---

        // 1. Open CreateGameComponent
        clickOn("#createGameButton");
        waitForFxEvents();

        // 2. Click Cancel
        clickOn("Cancel");
        waitForFxEvents();

        // 3. Open again
        clickOn("#createGameButton");
        waitForFxEvents();

        // 4. Fill fields and create
        clickOn((TextField) lookup("#gameNameField").query()).write("My New Game");
        clickOn((TextField) lookup("#passwordField").query()).write("secret");
        clickOn("Create");
        waitForFxEvents();
    }

    @Disabled("TODO: Fix JoinGameComponent test")
    @Test
    public void testJoinGameComponent_CancelAndJoinWithErrors() {
        // Mock the service for joining games
        doAnswer(invocation -> {
            String password = invocation.getArgument(2, String.class);
            switch (password) {
                case "400": return MockingUtil.error("Validation Failed", "Bad Request", 400);
                case "401": return MockingUtil.error("wrong Password", "Unauthorized", 401);
                case "404": return MockingUtil.error("Game Not Found", "Not Found", 404);
                case "409": return MockingUtil.error("User Already joined", "Conflict", 409);
                case "429": return MockingUtil.error("Rate limit reached", "Too Many Requests", 429);
                case "500": return MockingUtil.error("Internal Server Error", "Server Error", 500);
                case "correct_password": return MockingUtil.success(new Member("c", "u", GAME_1._id(), OWN_USER._id(), false, "#FF0000", false));
                default: return MockingUtil.error("joining failed", "Some Error", 503);
            }
        }).when(testComponent.gameMembersService()).createGameMember(anyString(), anyBoolean(), anyString(), anyString(), anyBoolean());

        // Ensure GAME_1 is in the open games list
        Platform.runLater(() -> mainLobbyController.gamesList.add(GAME_1));
        waitForFxEvents();

        // 1. Open JoinGameComponent by clicking on the game
        clickOn(GAME_1.name());
        waitForFxEvents();

        // 2. Click Cancel
        clickOn("Cancel");
        waitForFxEvents();

        // 3. Open again
        clickOn(GAME_1.name());
        waitForFxEvents();

        // 4. Test password visibility toggle
        clickOn((Button) lookup("#passwordVisibleButton").query());
        waitForFxEvents();
        clickOn((Button) lookup("#passwordVisibleButton").query());
        waitForFxEvents();

        // 5. Test all error cases
        String[] errorPasswords = {"400", "401", "404", "409", "429", "500", "default"};
        for (String pw : errorPasswords) {
            clickOn((TextField) lookup("#passwordField").query()).eraseText(20).write(pw);
            clickOn("Join");
            waitForFxEvents();
            assertTrue(lookup("#errorLabel").queryAs(Label.class).isVisible());
        }

        // 6. Test successful join
        clickOn((TextField) lookup("#passwordField").query()).eraseText(20).write("correct_password");
        clickOn("Join");
        waitForFxEvents();

        // Verify navigation to game lobby
        verify(app).show(eq("gameLobby"), any(Map.class));
    }


    @Disabled("too complicated")
    @Test
    public void testDirectMessageOpenCloseAndMessaging() throws Exception {
        // WS subject
        Subject<Event<Message>> groupSubj = BehaviorSubject.create();
        doReturn(groupSubj)
            .when(testComponent.webSocketClient())
            .listen("groups." + GROUP_1._id() + ".messages.*.*", Message.class);
        // Open direct message via chat button in friend list
        Platform.runLater(() -> {
            BurgerMenuComponent burger = mainLobbyController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.friendListButton.fire();
            // Find FriendListComponent and locate ChatUserComponent for USER_2
            FriendListComponent flc = mainLobbyController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof FriendListComponent)
                .map(c -> (FriendListComponent) c)
                .reduce((first, second) -> second)
                .orElseThrow();
            // Among all chatButtons, find the one belonging to USER_2
            for (javafx.scene.Node node : flc.lookupAll("#chatButton")) {
                Button btn = (Button) node;
                ChatUserComponent cuc = (ChatUserComponent) btn.getParent();
                Label uname = (Label) cuc.lookup("#username");
                if (USER_2.name().equals(uname.getText())) {
                    // Trigger MouseEvent handler directly
                    btn.getOnMouseClicked().handle(null);
                    break;
                }
            }
        });
        waitForFxEvents();
        // Verify DirectMessage UI opened via messageField
        TextField field = lookup("#messageField").query();
        assertTrue(field.isVisible());
        // Initial messages count
        VBox msgBox = lookup("#messageContainer").query();
        assertEquals(2, msgBox.getChildren().size());
        // Receive WS new message
        Message m3 = new Message("2021-01-01T12:05:00Z", "2021-01-01T12:05:00Z", "m3",
            USER_2._id(), "WSMsg");
        Platform.runLater(() -> groupSubj.onNext(new Event<>(
            "groups." + GROUP_1._id() + ".messages.created", m3
        )));
        waitForFxEvents();
        assertEquals(3, msgBox.getChildren().size());
        // Send new message
        Button sendBtn = lookup("#sendButton").query();
        interact(() -> field.setText("TestMsg"));
        interact(() -> sendBtn.getOnMouseClicked().handle(null));
        waitForFxEvents();
        verify(testComponent.messagesRepository()).createMessage(
            eq("groups"), eq(GROUP_1._id()),
            any(de.uniks.stp25.settletp.model.dto.CreateMessageDto.class)
        );
        assertEquals("", field.getText());
        // Close DM and verify UI is hidden
        Button closeBtn = lookup("#closeButton").query();
        interact(closeBtn::fire);
        waitForFxEvents();
        assertFalse(field.isVisible());
    }
}
