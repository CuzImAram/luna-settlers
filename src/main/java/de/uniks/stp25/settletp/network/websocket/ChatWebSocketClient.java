package de.uniks.stp25.settletp.network.websocket;


import de.uniks.stp25.settletp.util.AppLogger;
import javax.inject.Inject;

public class ChatWebSocketClient {

    public static final AppLogger log = AppLogger.of(ChatWebSocketClient.class);

    @Inject
    WebSocket socket;

    @Inject
    public ChatWebSocketClient() {
    }

    public void connect() {
        socket.connect();
    }

    public void sendMessage(String message) {
        log.debug("WS", "Sending message: {}", message);
        socket.sendMessage(message);
    }

    public boolean isConnected() {
        return socket.getSession() != null && socket.getSession().isOpen();
    }
}