package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.di.components.ChatMessageWSComponent;
import de.uniks.stp25.settletp.di.components.DaggerChatMessageWSComponent;

import javax.inject.Inject;

public class ChatWebSocketClient {

    private final ChatMessagesWebSocket socket;

    @Inject
    public ChatWebSocketClient(ChatMessagesWebSocket socket) {
        this.socket = socket;
    }

    public void connect() {
        socket.connect();
    }

    public void sendMessage(String message) {
        socket.sendMessage(message);
    }

    public boolean isConnected() {
        return socket.getSession() != null && socket.getSession().isOpen();
    }
}