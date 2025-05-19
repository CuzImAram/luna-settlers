package de.uniks.stp25.settletp.services.websocket;

import de.uniks.stp25.settletp.util.AppLogger;
import jakarta.websocket.Session;
import javax.inject.Inject;

public class ChatMessageService {

    public static final AppLogger log = AppLogger.of(ChatMessageService.class);

    @Inject
    public ChatMessageService() {
    }

    public void onConnect(Session session) {
        // Handle connection
        log.debug("Chat", "Connected to chat messages");
    }

    public void onDisconnect(Session session) {
        // Handle disconnection
        log.debug("Chat", "Disconnected from chat messages");
    }

    public void handleIncomingMessage(String message, Session session) {
        // Handle incoming message
        log.debug("Chat", "Received message: {}", message);
    }
}
