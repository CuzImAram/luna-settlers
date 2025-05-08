package de.uniks.stp25.settletp.services;

import jakarta.websocket.Session;
import netscape.javascript.JSObject;

public class ChatMessageService {
    private Session session;
    public void onConnect(Session session) {
        // Handle connection
        this.session = session;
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
    public void subscribe(String topic) {
        // Subscribe to the chat messages

        this.session.getAsyncRemote().sendText(topic);
    }
}
