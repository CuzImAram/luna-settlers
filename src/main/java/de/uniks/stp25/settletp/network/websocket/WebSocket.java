package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.websocket.ChatMessageService;
import jakarta.websocket.*;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.net.URI;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

@Singleton
public class WebSocket extends Endpoint {

    private Session session;
    private final MessageDispatcher dispatcher = new MessageDispatcher();
    private final String uri = "wss://pioneers.uniks.de/ws/v1/events";
    private String jwt;

    @Inject
    TokenProvider tokenProvider;

    @Inject
    ChatMessageService chatMessageService;

    @Inject
    public WebSocket() {
    }

    public synchronized void connect() {
        if (session != null && session.isOpen()) return; // already connected

        try {
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            jwt = tokenProvider.getAccessToken();

            ClientEndpointConfig config = ClientEndpointConfig.Builder.create()
                    .configurator(new ClientEndpointConfig.Configurator() {
                        @Override
                        public void beforeRequest(Map<String, List<String>> headers) {
                            headers.put("Authorization", Collections.singletonList("Bearer " + jwt));
                        }
                    })
                    .build();

            container.connectToServer(this, config, URI.create(uri));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void ensureConnected() {
        if (session == null || !session.isOpen()) {
            connect();
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig config) {
        this.session = session;
        chatMessageService.onConnect(session);
        session.addMessageHandler(dispatcher);
    }

    @Override
    public void onClose(Session session, CloseReason reason) {
        chatMessageService.onDisconnect(session);
        this.session = null;
    }

    @Override
    public void onError(Session session, Throwable thr) {
        System.err.println("❌ WebSocket error: " + thr.getMessage());
    }

    public void sendMessage(String message) {
        ensureConnected();
        if (session.isOpen()) {
            System.out.println("2. Sending message: " + message);
            session.getAsyncRemote().sendText(message);
        }
    }

    public void subscribeTo(String pattern) {
        String message = String.format("{\"event\":\"%s\",\"data\":\"%s\"}", "subscribe", pattern);
        System.out.println("📩 Subscribing to: " + message);
        sendMessage(message);
    }

    public void addMessageHandler(String pattern, Consumer<String> handler) {
        Pattern regex = Pattern.compile(pattern.replace(".", "\\.").replace("*", "[^.]+"));
        dispatcher.addHandler(regex, handler);
    }

    public void removeMessageHandler(Consumer<String> handler) {
        dispatcher.removeHandler(handler);
    }

    public Session getSession() {
        return session;
    }
}