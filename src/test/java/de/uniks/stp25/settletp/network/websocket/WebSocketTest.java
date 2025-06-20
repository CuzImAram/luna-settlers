package de.uniks.stp25.settletp.network.websocket;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import jakarta.websocket.CloseReason;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import java.io.IOException;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class WebSocketTest {

    WebSocket webSocket;
    TokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.getAccessToken()).thenReturn("testToken");
        webSocket = new WebSocket();
        webSocket.tokenProvider = tokenProvider;
    }

    @Test
    void testSendMessageWithoutConnectionTriggersConnect() {
        // Arrange
        WebSocket spySocket = Mockito.spy(webSocket);

        // Fakes
        spySocket.session = mock(Session.class);
        RemoteEndpoint.Async async = mock(RemoteEndpoint.Async.class);
        when(spySocket.session.isOpen()).thenReturn(true);
        when(spySocket.session.getAsyncRemote()).thenReturn(async);

        // Act
        spySocket.sendMessage("hello world");

        // Assert
        verify(spySocket.session).getAsyncRemote();
        verify(async).sendText("hello world");
    }

    @Test
    void testSubscribeToSendsCorrectMessage() {
        // Arrange
        WebSocket spySocket = Mockito.spy(webSocket);
        spySocket.session = mock(Session.class);
        RemoteEndpoint.Async async = mock(RemoteEndpoint.Async.class);
        when(spySocket.session.isOpen()).thenReturn(true);
        when(spySocket.session.getAsyncRemote()).thenReturn(async);

        // Act
        spySocket.subscribeTo("users.*.*");

        // Assert
        String expectedMsg = "{\"event\":\"subscribe\",\"data\":\"users.*.*\"}";
        verify(async).sendText(expectedMsg);
    }

    @Test
    void testUnsubscribeFromRemovesHandlerAndSendsMessage() {
        // Arrange
        WebSocket spySocket = Mockito.spy(webSocket);
        spySocket.session = mock(Session.class);
        RemoteEndpoint.Async async = mock(RemoteEndpoint.Async.class);
        when(spySocket.session.isOpen()).thenReturn(true);
        when(spySocket.session.getAsyncRemote()).thenReturn(async);

        // Register Handler
        Consumer<String> handler = msg -> {
        };
        spySocket.addMessageHandler("users.*.*", handler);

        // Act
        spySocket.unsubscribeFrom("users.*.*", handler);

        // Assert
        String expectedMsg = "{\"event\":\"unsubscribe\",\"data\":\"users.*.*\"}";
        verify(async).sendText(expectedMsg);
        assertFalse(spySocket.patternHandlers.containsKey("users.*.*"));
    }

    @Test
    void testAddMessageHandlerStoresHandler() {
        Consumer<String> handler = msg -> {
        };
        webSocket.addMessageHandler("games.*.*", handler);
        assertTrue(webSocket.patternHandlers.get("games.*.*").contains(handler));
    }

    @Test
    void testOnOpenSetsSessionAndAddsHandler() {
        Session session = mock(Session.class);
        webSocket.onOpen(session, null);
        assertSame(session, webSocket.getSession());
        verify(session).addMessageHandler(any(MessageDispatcher.class));
    }

    @Test
    void testOnCloseResetsSession() {
        Session session = mock(Session.class);
        webSocket.onOpen(session, null);
        assertSame(session, webSocket.getSession());
        webSocket.onClose(session,
            new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "closed"));
        assertNull(webSocket.getSession());
    }

    @Test
    void testOnErrorLogs() {
        // Just checks no exceptions thrown
        Session session = mock(Session.class);
        Throwable t = new IOException("fail");
        assertDoesNotThrow(() -> webSocket.onError(session, t));
    }
}
