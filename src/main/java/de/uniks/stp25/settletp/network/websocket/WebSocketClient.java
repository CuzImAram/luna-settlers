package de.uniks.stp25.settletp.network.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.CustomObjectMapper;
import io.reactivex.rxjava3.core.Observable;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WebSocketClient {

    public static final AppLogger log = AppLogger.of(WebSocketClient.class);

    @Inject
    CustomObjectMapper objectMapper;

    @Inject
    WebSocket webSocket;

    @Inject
    public WebSocketClient() {
    }

    private synchronized void checkConnection() {
        if (webSocket.getSession() == null || !webSocket.getSession().isOpen()) {
            webSocket.connect();
        }
    }

    public <T> Observable<Event<T>> listen(String pattern, Class<T> type) {
        // Skip WebSocket subscriptions during headless TestFX runs
        if (Boolean.getBoolean("testfx.headless")) {
            log.debug("WS", "Headless mode, skipping WS listen for pattern {}", pattern);
            return Observable.never();
        }
        log.info("WS", "Open WebSocket subscription for pattern: {}", pattern);
        return Observable.create(emitter -> {
            checkConnection();
            Consumer<String> handler = message -> {
                try {
                    JsonNode node = objectMapper.get().readTree(message);
                    JsonNode eventNode = node.get("event");
                    // ignore messages without 'event'
                    if (eventNode == null || eventNode.isNull()) {
                        log.warn("WS", "Ignoring WS message without 'event': {}", message);
                        return;
                    }
                    String eventName = eventNode.asText();
                    JsonNode dataNode = node.get("data");
                    T data = dataNode == null || dataNode.isNull()
                        ? null
                        : objectMapper.get().treeToValue(dataNode, type);
                    emitter.onNext(new Event<>(eventName, data));
                } catch (Exception e) {
                    emitter.onError(e);
                }
            };

            webSocket.addMessageHandler(pattern, handler);
            webSocket.subscribeTo(pattern);

            emitter.setCancellable(() -> webSocket.unsubscribeFrom(pattern, handler));
        });
    }

    /**
     * Closes the underlying websocket connection. After calling this method, no further messages
     * will be received and the client can be garbage-collected. It is safe to call this multiple
     * times.
     */
    public void close() {
        try {
            if (webSocket != null && webSocket.getSession() != null && webSocket.getSession()
                .isOpen()) {
                log.info("WS", "Closing WebSocket session…");
                webSocket.getSession().close();
            }
        } catch (Exception e) {
            log.error("WS", "Error while closing WebSocket session", e);
        }
    }
}