package de.uniks.stp25.settletp.network.websocket;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class WebSocketConnectTest {

    @Test
    void testConnectOpensWebSocketContainerAndConnects() throws Exception {
        // Arrange
        TokenProvider tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.getAccessToken()).thenReturn("testToken");
        WebSocket ws = new WebSocket();
        ws.tokenProvider = tokenProvider;

        // Mock the WebSocketContainer
        WebSocketContainer container = mock(WebSocketContainer.class);

        // Use static mocking for ContainerProvider.getWebSocketContainer()
        try (MockedStatic<ContainerProvider> containerProviderMock = Mockito.mockStatic(
            ContainerProvider.class)) {
            containerProviderMock.when(ContainerProvider::getWebSocketContainer)
                .thenReturn(container);

            // Act
            ws.connect();

            // Assert
            // verify connectToServer was called (the Endpoint instance must be ws)
            verify(container, atLeastOnce()).connectToServer(
                eq(ws),
                any(ClientEndpointConfig.class),
                eq(URI.create("wss://pioneers.uniks.de/ws/v1/events"))
            );
        }
    }

    @Test
    void testConnectSkipsIfAlreadyConnected() {
        // Arrange
        WebSocket ws = new WebSocket();
        Session session = mock(Session.class);
        ws.tokenProvider = mock(TokenProvider.class);
        ws.session = session;
        when(session.isOpen()).thenReturn(true);

        // Act
        ws.connect();

        // Assert
        // Should not throw and should not try to connect again (would NPE if tried)
        assertSame(session, ws.getSession());
    }
}