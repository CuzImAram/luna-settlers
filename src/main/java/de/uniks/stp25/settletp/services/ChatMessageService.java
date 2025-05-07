package de.uniks.stp25.settletp.services;

import jakarta.websocket.Session;

public class ChatMessageService {
    public void onConnect(Session session) {}
    public void onDisconnect(Session session) {}
    public void onMessage(String message){}
    public void handleIncomingMessage(String message, Session session) {
        // Handle incoming message
        System.out.println("📩 Received: " + message);
    }
    private void subscribe(Session session, String topic) {
        session.getAsyncRemote().sendText(topic);
    }
}
