package de.uniks.stp25.settletp.network.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.CustomObjectMapper;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.ObjectMapper;

@Singleton
public class WebSocketClient {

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
            System.out.println("Listening to WebSocket events with pattern: " + pattern);
            Consumer<String> handler = message -> {
                try {
                    JsonNode node = objectMapper.get().readTree(message);
                    String eventName = node.get("event").asText();
                    T data = objectMapper.get().treeToValue(node.get("data"), type);
                    emitter.onNext(new Event<>(eventName, data)); // ✅ emit correct type
                } catch (Exception e) {
                    emitter.onError(e);
                }
            };

            webSocket.addMessageHandler(pattern, handler);
            webSocket.subscribeTo(pattern);

            emitter.setCancellable(() -> webSocket.removeMessageHandler(handler));
        });
    }

    private String webSocketMessageFormatter(String event, String data) {
        return String.format("{\"event\":\"%s\",\"data\":\"%s\"}", event, data);
    }
}