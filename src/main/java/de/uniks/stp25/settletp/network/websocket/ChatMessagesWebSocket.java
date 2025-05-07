package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.services.ChatMessageService;
import jakarta.websocket.*;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;


public class ChatMessagesWebSocket extends Endpoint {
    private Session session;
    private final ChatMessageService chatMessageService = new ChatMessageService();

    public ChatMessagesWebSocket(String uri, String jwt) {
        try {
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();

            ClientEndpointConfig config = ClientEndpointConfig.Builder.create()
                    .configurator(new ClientEndpointConfig.Configurator() {
                        @Override
                        public void beforeRequest(Map<String, List<String>> headers) {
                            headers.put("Authorization", Collections.singletonList("Bearer " + jwt));
                        }
                    }).build();

            container.connectToServer(this, config, URI.create(uri));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig config) {
        this.session = session;
        System.out.println("✅ WebSocket connected");
        chatMessageService.onConnect(session);
        chatMessageService.subscribe(session);

        session.addMessageHandler(String.class, message -> {
            System.out.println("📩 Received: " + message);
            chatMessageService.handleIncomingMessage(message, session);
        });
    }

    @Override
    public void onClose(Session session, CloseReason reason) {
        System.out.println("🔌 WebSocket closed: " + reason);
        chatMessageService.onDisconnect(session);
    }

    @Override
    public void onError(Session session, Throwable thr) {
        System.err.println("❌ WebSocket error: " + thr.getMessage());
    }

    public void sendMessage(String message) {
        if (session != null && session.isOpen()) {
            session.getAsyncRemote().sendText(message);
        }
    }
}
