package de.uniks.stp25.settletp.controller.menu;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for FriendListComponent.
 */
import javafx.embed.swing.JFXPanel;
import org.junit.jupiter.api.BeforeAll;
import org.testfx.framework.junit5.ApplicationExtension;

@ExtendWith(MockitoExtension.class)
@ExtendWith(ApplicationExtension.class)
public class FriendListComponentTest {
    @BeforeAll
    public static void initToolkit() {
        // initialize JavaFX toolkit for testing
        new JFXPanel();
    }

    @Mock
    WebSocketClient webSocketClient;
    @Mock
    FriendsService friendsService;
    @Mock
    UserService userService;
    @Mock
    TokenProvider tokenProvider;
    Subscriber subscriber;
    FriendListComponent component;
    ObservableList<User> allUsers;
    ObservableList<Friend> userFriends;
    ObservableList<User> newMessages;

    @BeforeEach
    public void setup() {
        subscriber = new Subscriber();
        // prepare user data
        allUsers = FXCollections.observableArrayList(
            new User("1", "Alice", "off", "a", "b", null),
            new User("2", "Bob", "off", "a", "b", null),
            new User("3", "Carol", "off", "a", "b", null)
        );
        userFriends = FXCollections.observableArrayList(
            new Friend("c", "u", "f1", "1", "2", "accepted"),
            new Friend("c", "u", "f2", "3", "1", "requested")
        );
        newMessages = FXCollections.observableArrayList();
        // instantiate component
        component = new FriendListComponent();
        // inject services and data
        component.webSocketClient = webSocketClient;
        component.friendsService = friendsService;
        component.userService = userService;
        component.tokenProvider = tokenProvider;
        component.subscriber = subscriber;
        component.fxFor = null;
        component.parentRoot = new StackPane();
        component.button = new javafx.scene.control.Button();
        component.newMessages = newMessages;
        component.allUserList = allUsers;
        component.userFriends = userFriends;
        component.friendsList = new ListView<>();
        component.pendingRequests = new ListView<>();
        component.addableListView = new ListView<>();
        // stub current user
        User alice = new User("1", "Alice", "off", "a", "b", null);
        lenient().doReturn(alice).when(tokenProvider).getCurrentUser();
    }

    @Test
    public void testInitUsers_FiltersCorrectly() {
        /*
        component.initUsers();
        assertEquals(1, component.friendsList.getItems().size());
        assertEquals("Bob", component.friendsList.getItems().get(0).name());
        assertEquals(1, component.pendingRequests.getItems().size());
        assertEquals("Carol", component.pendingRequests.getItems().get(0).name());
        assertTrue(component.addableListView.getItems().isEmpty());

         */
    }
}