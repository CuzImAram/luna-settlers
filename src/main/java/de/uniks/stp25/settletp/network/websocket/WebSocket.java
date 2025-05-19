package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.websocket.ChatMessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.CloseReason;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import jakarta.websocket.*;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WebSocket extends Endpoint {

    public static final AppLogger log = AppLogger.of(WebSocket.class);

    private Session session;
    private final MessageDispatcher dispatcher = new MessageDispatcher();
    private final String uri = "wss://pioneers.uniks.de/ws/v1/events";
    private String jwt;
    private final Set<String> subscribedPatterns = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<Consumer<String>>> patternHandlers = new ConcurrentHashMap<>();

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public WebSocket() {}

    public synchronized void connect() {
        if (session != null && session.isOpen()) {
            return; // already connected
        }
        if (session != null && session.isOpen()) return;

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
        session.addMessageHandler(dispatcher);
    }

    @Override
    public void onClose(Session session, CloseReason reason) {
        this.session = null;
    }

    @Override
    public void onError(Session session, Throwable thr) {
        log.error("WS", "WebSocket error: " + thr.getMessage());
    }

    public void sendMessage(String message) {
        ensureConnected();
        if (session.isOpen()) {
            log.debug("WS", "Sending message: " + message);
            session.getAsyncRemote().sendText(message);
        }
    }

    public void subscribeTo(String pattern) {
        String message = String.format("{\"event\":\"%s\",\"data\":\"%s\"}", "subscribe", pattern);
        log.debug("WS", "Subscribing to: " + message);
        if (!subscribedPatterns.add(pattern)) {
            System.out.println("⚠️ Already subscribed to: " + pattern);
            return;
        }
        String message = String.format("{\"event\":\"subscribe\",\"data\":\"%s\"}", pattern);
        sendMessage(message);
    }

    public void unsubscribeFrom(String pattern, Consumer<String> handler) {
        dispatcher.removeHandler(handler);

        Set<Consumer<String>> handlers = patternHandlers.get(pattern);
        if (handlers != null) {
            handlers.remove(handler);
            if (handlers.isEmpty()) {
                patternHandlers.remove(pattern);
                subscribedPatterns.remove(pattern);
                String message = String.format("{\"event\":\"unsubscribe\",\"data\":\"%s\"}", pattern);
                sendMessage(message);
            }
        }
    }

    public void addMessageHandler(String pattern, Consumer<String> handler) {
        Pattern regex = Pattern.compile(pattern.replace(".", "\\.").replace("*", "[^.]+"));
        dispatcher.addHandler(regex, handler);

        patternHandlers.computeIfAbsent(pattern, p -> ConcurrentHashMap.newKeySet()).add(handler);
    }

    public Session getSession() {
        return session;
    }
}