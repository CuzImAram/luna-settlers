package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.User;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.input.MouseEvent;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ChatUserComponentTest extends ControllerTest {

    Subscriber subscriber;
    ChatUserComponent component;

    public final ObjectProperty<User> mockCurrentUserProperty = new SimpleObjectProperty<>(
        OWN_USER);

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
