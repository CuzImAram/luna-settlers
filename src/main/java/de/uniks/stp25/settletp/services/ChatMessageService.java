package de.uniks.stp25.settletp.services;

import jakarta.websocket.Session;

public class ChatMessageService {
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
    public void subscribe(Session session) {
        // Subscribe to the chat messages
        String subscribeJson = "{\"event\":\"subscribe\",\"data\":\"groups.gloabal.messages.*\"}";
        session.getAsyncRemote().sendText(subscribeJson);
    }
}
