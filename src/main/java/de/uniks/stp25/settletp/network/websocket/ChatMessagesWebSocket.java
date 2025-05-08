package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.di.components.ChatMessageWSComponent;
import de.uniks.stp25.settletp.di.components.DaggerChatMessageWSComponent;
import de.uniks.stp25.settletp.services.ChatMessageService;
import jakarta.websocket.*;

import javax.inject.Inject;
import javax.inject.Named;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;


public class ChatMessagesWebSocket extends Endpoint {
    private Session session;

    ChatMessageWSComponent chatMessageWSComponent = DaggerChatMessageWSComponent.create();
    ChatMessageService chatMessageService = chatMessageWSComponent.chatMessageService();
    private final String uri;
    private final String jwt;

    @Inject
    public ChatMessagesWebSocket(@Named("wsUri") String uri, @Named("jwt") String jwt) {

        this.uri = uri;
        this.jwt = jwt;
    }

    public void connect() {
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
        chatMessageService.onConnect(session);
        session.addMessageHandler(String.class, message -> {
            chatMessageService.handleIncomingMessage(message, session);
        });
    }

    @Override
    public void onClose(Session session, CloseReason reason) {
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
    public Session getSession() {
        return this.session;
    }

}
