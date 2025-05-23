package de.uniks.stp25.settletp.network.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.CustomObjectMapper;
import io.reactivex.rxjava3.core.Observable;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;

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
            return Observable.<Event<T>>never();
        }
        return Observable.create(emitter -> {
            checkConnection();
            log.debug("WS", "Listening to pattern {}", pattern);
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
}