package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.AppLogger;
import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.CloseReason;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;


@Singleton
public class WebSocket extends Endpoint {

    public static final AppLogger log = AppLogger.of(WebSocket.class);

    Session session;
    private final MessageDispatcher dispatcher = new MessageDispatcher();
    private final String uri = "wss://pioneers.uniks.de/ws/v3/events";
    private String jwt;
    private final Set<String> subscribedPatterns = ConcurrentHashMap.newKeySet();
    final Map<String, Set<Consumer<String>>> patternHandlers = new ConcurrentHashMap<>();

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public WebSocket() {
    }

    public synchronized void connect() {
        if (session != null && session.isOpen()) {
            // Already connected – nothing to do.
            return;
        }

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

            // Prefer the v2 WebSocket endpoint (current production). If the connection attempt
            // fails we will fall back to the legacy v1 URL below so older server versions still
            // work.  A 503 (Service Unavailable) response – as observed recently – is a strong
            // indicator that the requested endpoint is no longer supported, therefore we try v2
            // first.

            String primaryUri = this.uri; // v2
            try {
                container.connectToServer(this, config, URI.create(primaryUri));
                log.info("WS", "Connected to WebSocket endpoint {}", primaryUri);
            } catch (Exception primaryEx) {
                log.warn("WS", "Connection to {} failed ({}). Trying legacy /v1/ endpoint…",
                    primaryUri,
                    primaryEx.getMessage());

                String legacyUri = "wss://pioneers.uniks.de/ws/v3/events";
                container.connectToServer(this, config, URI.create(legacyUri));
                log.info("WS", "Connected to legacy WebSocket endpoint {}", legacyUri);
            }
        } catch (Exception e) {
            log.error("WS", "error while connecting to WebSockets", e);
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
        dispatcher.removeAllHandlers();
        subscribedPatterns.clear();
        patternHandlers.clear();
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

    /**
     * Subscribe to a server side WebSocket event pattern. Every call will only send the subscribed
     * message once for a given pattern – duplicate invocations are ignored.
     *
     * @param pattern The (pioneers-style) subscribe pattern, e.g. {@code "users.*.*"}
     */
    public void subscribeTo(String pattern) {
        // Guard against duplicate subscribe calls so that we do not overload the server with
        // unnecessary subscribe messages. The {@link #subscribedPatterns} set keeps track of all
        // patterns that have already been announced to the server.
        if (!subscribedPatterns.add(pattern)) {
            log.warn("WS", "Already subscribed to pattern '{}', skipping", pattern);
            return;
        }

        String message = String.format(
            "{\"event\":\"subscribe\",\"data\":\"%s\"}", pattern);
        log.debug("WS", "Subscribing to: {}", message);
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
                String message = String.format("{\"event\":\"unsubscribe\",\"data\":\"%s\"}",
                    pattern);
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