package de.uniks.stp25.settletp.network.websocket;

import jakarta.websocket.ClientEndpoint;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;

import java.net.URI;

@ClientEndpoint
public class ChatMessagesWebSocket {
    Session session;
    public ChatMessagesWebSocket(Session session, String jwt) {
        try {
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            container.connectToServer(this, URI.create("https://pioneers.uniks.de/api/v1/ws/v1/events"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
