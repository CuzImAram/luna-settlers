package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.services.ChatMessageService;
import jakarta.websocket.*;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;


public class ChatMessagesWebSocket extends Endpoint {
    Session session;
    ChatMessageService chatMessageService = new ChatMessageService();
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
    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        this.session = session;
        chatMessageService.onConnect(session);
    }

    @OnMessage
    public void onMessage(String message) {
        chatMessageService.handleIncomingMessage(message,this.session);
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        chatMessageService.onDisconnect(session);
    }
}
