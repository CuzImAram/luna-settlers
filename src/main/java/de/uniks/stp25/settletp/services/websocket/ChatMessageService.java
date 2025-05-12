package de.uniks.stp25.settletp.services.websocket;

import jakarta.websocket.Session;

import javax.inject.Inject;

public class ChatMessageService {

    @Inject
    public ChatMessageService() {
        // Constructor
    }

    public void onConnect(Session session) {
        // Handle connection

        System.out.println("📩 Connected to chat messages");
    }
    public void onDisconnect(Session session) {
        // Handle disconnection
        System.out.println("📩 Disconnected from chat messages");
    }
    public void handleIncomingMessage(String message, Session session) {
        // Handle incoming message
        System.out.println("📩 Received: " + message);
    }
}
