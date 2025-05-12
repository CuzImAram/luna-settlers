package de.uniks.stp25.settletp.network.websocket;



import javax.inject.Inject;

public class ChatWebSocketClient {

    @Inject
    ChatMessagesWebSocket socket;

    @Inject
    public ChatWebSocketClient() {
    }

    public void connect() {
        socket.connect();
    }

    public void sendMessage(String message) {
        System.out.println("Sending message: " + message);
        socket.sendMessage(message);
    }

    public boolean isConnected() {
        return socket.getSession() != null && socket.getSession().isOpen();
    }
}