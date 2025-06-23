package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.network.*;
import io.reactivex.rxjava3.subjects.*;
import java.util.*;
import java.util.function.*;
import javafx.beans.property.*;
import javafx.stage.*;
import org.junit.jupiter.api.extension.*;
import org.mockito.junit.jupiter.*;


// This class is used to declare variables and mocking for InGameTests
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class InGameControllerTest extends ControllerTest {

    protected InGameController inGameController;


    public Subject<Event<Game>> gameSubject = BehaviorSubject.create();
    public Subject<Event<Member>> membersSubject = BehaviorSubject.create();
    public Subject<Event<Message>> messagesSubject = BehaviorSubject.create();
    public Subject<Event<List<User>>> usersSubject = BehaviorSubject.create();
    public Subject<Event<List<Friend>>> friendsSubject = BehaviorSubject.create();
    public Subject<Event<Message>> groupMessageSubject = BehaviorSubject.create();
    public Subject<Event<User>> ownUserSubject = BehaviorSubject.create();
    public Subject<Event<Player>> ownPlayerSubject = BehaviorSubject.create();
    public Subject<Event<Building>> buildingSubject = BehaviorSubject.create();
    public Subject<Event<Map>> mapSubject = BehaviorSubject.create();
    public Subject<Event<State>> stateSubject = BehaviorSubject.create();
    public Subject<Event<Move>> moveSubject = BehaviorSubject.create();
    public ObjectProperty<User> mockCurrentUserProperty = new SimpleObjectProperty<>(OWN_USER);

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.inGameController = testComponent.inGameController().get();
        inGameController.game = GAME_2;

        doReturn(mockCurrentUserProperty).when(testComponent.tokenProvider()).currentUserProperty();

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject)
            .when(testComponent.webSocketBus())
            .memberEvents(any(Predicate.class));
        doReturn(messagesSubject)
            .when(testComponent.webSocketBus())
            .gameMessageEvents(any(Predicate.class));
        doReturn(ownPlayerSubject)
            .when(testComponent.webSocketBus())
            .playerEvents(any(Predicate.class));
        doReturn(stateSubject).when(testComponent.webSocketBus())
            .stateEvents(any(Predicate.class));
        doReturn(mapSubject)
            .when(testComponent.webSocketBus())
            .mapEvents(any(Predicate.class));
        doReturn(buildingSubject)
            .when(testComponent.webSocketBus())
            .buildingEvents(any(Predicate.class));
        doReturn(moveSubject)
            .when(testComponent.webSocketBus())
            .moveEvents(any(Predicate.class));
        // MOCK WEBSOCKET BUS for game cache update events
        doReturn(gameSubject).when(testComponent.webSocketBus())
            .gameEvents(any(Predicate.class));

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject).when(testComponent.webSocketBus())
            .memberEvents(any(Predicate.class));
        doReturn(messagesSubject).when(testComponent.webSocketBus())
            .gameMessageEvents(any(Predicate.class));

        doReturn(null)
            .when(app).show(any());

        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        app.show(this.inGameController);

        lenient().doReturn(null).when(app).show(any(String.class));
    }
}
