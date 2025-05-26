package de.uniks.stp25.settletp.controller;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.List;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MainLobbyControllerTest extends ControllerTest {

    protected MainLobbyController mainLobbyController;

    public Subject<Event<List<Game>>> gamesSubject = BehaviorSubject.create();
    public Subject<Event<List<User>>> usersSubject = BehaviorSubject.create();
    public Subject<Event<List<Friend>>> friendsSubject = BehaviorSubject.create();
    public Subject<Event<Message>> groupMessageSubject = BehaviorSubject.create();
    public Subject<Event<User>> ownUserSubject = BehaviorSubject.create();

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.mainLobbyController = testComponent.mainLobbyController().get();

        // -----------------------------------------------------------------------------------------
        // REST mocks
        doReturn(Observable.just(List.of()))
            .when(testComponent.gamesRepository()).getGames();
        doReturn(Observable.just(List.of(OWN_USER, USER_2)))
            .when(testComponent.userRepository()).getUsers();
        doReturn(OWN_USER)
            .when(testComponent.tokenProvider()).getCurrentUser();
        doReturn(Observable.never())
            .when(testComponent.friendsRepository()).getFriends(any(), any());
        // -----------------------------------------------------------------------------------------

        // -----------------------------------------------------------------------------------------
        // WebSocket mocks
        doReturn(gamesSubject)
            .when(testComponent.webSocketClient())
            .listen("games.*.*", Game.class);
        doReturn(usersSubject)
            .when(testComponent.webSocketClient())
            .listen("users.*.*", User.class);
        doReturn(friendsSubject)
            .when(testComponent.webSocketClient())
            .listen("users.*.friends.*.*", Friend.class);
        doReturn(groupMessageSubject)
            .when(testComponent.webSocketClient())
            .listen("groups.*.messages.*.created", Message.class);
        doReturn(ownUserSubject)
            .when(testComponent.webSocketClient())
            .listen("users." + OWN_USER._id() + ".updated", User.class);

        // ---------------------------------------------------------------------------------------------

        app.show(mainLobbyController);
        waitForFxEvents();
    }


    @Test
    public void test() {
        assertEquals("Luna Settlers - Lobby", stage.getTitle());
    }
}
