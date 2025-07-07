package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.model.*;
import javafx.beans.property.*;
import javafx.scene.input.*;
import org.fulib.fx.controller.*;
import org.junit.jupiter.api.*;

public class ChatUserComponentTest extends ControllerTest {

    Subscriber subscriber;
    ChatUserComponent component;

    public ObjectProperty<User> mockCurrentUserProperty = new SimpleObjectProperty<>(OWN_USER);

    @BeforeEach
    public void setup() {
        subscriber = new Subscriber();
        // instantiate component
        component = new ChatUserComponent();
        // inject services and data
        component.friendsService = testComponent.friendsService();
        component.subscriber = subscriber;
        component.tokenProvider = testComponent.tokenProvider();
        component.user = USER_2;
        // stub current user
        doReturn(mockCurrentUserProperty).when(testComponent.tokenProvider()).currentUserProperty();
    }


    private MouseEvent mockMouseEvent() {
        return mock(MouseEvent.class, RETURNS_DEEP_STUBS);
    }

    @Test
    public void testHandleDeclineRequest() {
        interact(() -> component.handleDeclineRequest(mockMouseEvent()));

        verify(component.friendsService.friendsRepository).deleteFriend("1", "2");
    }

    @Test
    public void testHandleAcceptRequest() {
        interact(() -> component.handleAcceptRequest(mockMouseEvent()));

        verify(component.friendsService.friendsRepository).updateFriendStatus(eq("2"), eq("1"),
            argThat(f -> f.status().equals("accepted")));
    }

    @Test
    public void testSendFriendRequest() {
        interact(() -> component.sendFriendRequest(mockMouseEvent()));

        verify(component.friendsService.friendsRepository).requestFriend("1", "2");
    }

}
