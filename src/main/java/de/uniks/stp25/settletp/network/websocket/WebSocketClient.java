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
        return Observable.create(emitter -> {
            checkConnection();
            log.debug("WS", "Listening to pattern {}", pattern);
            Consumer<String> handler = message -> {
                try {
                    JsonNode node = objectMapper.get().readTree(message);
                    String eventName = node.get("event").asText();
                    T data = objectMapper.get().treeToValue(node.get("data"), type);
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