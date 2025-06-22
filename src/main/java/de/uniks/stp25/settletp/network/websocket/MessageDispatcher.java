package de.uniks.stp25.settletp.network.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.uniks.stp25.settletp.util.AppLogger;
import jakarta.websocket.MessageHandler;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class MessageDispatcher implements MessageHandler.Whole<String> {

    public static final AppLogger log = AppLogger.of(MessageDispatcher.class);

    public record PatternHandler(Pattern pattern, Consumer<String> handler) {

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof PatternHandler(Pattern pattern1, Consumer<String> handler1))) {
                return false;
            }
            return pattern.pattern().equals(pattern1.pattern()) && handler.equals(
                handler1);
        }

        @Override
        public int hashCode() {
            return Objects.hash(pattern.pattern(), handler);
        }
    }

    private final List<PatternHandler> handlers = new CopyOnWriteArrayList<>();

    public void addHandler(Pattern pattern, Consumer<String> handler) {
        PatternHandler newHandler = new PatternHandler(pattern, handler);
        if (handlers.contains(newHandler)) {
            log.debug("WS", "⚠️ Duplicate handler ignored for pattern: {}", pattern);
            return;
        }
        handlers.add(newHandler);
    }

    public void removeHandler(Consumer<String> handler) {
        handlers.removeIf(ph -> ph.handler.equals(handler));
    }

    public void removeAllHandlers () {
        handlers.clear();
    }

    @Override
    public void onMessage(String message) {
        log.debug("WS", "Received WebSocket message: {}", message);
        try {
            JsonNode root = new ObjectMapper().readTree(message);
            // Safely extract the 'event' field; ignore messages without it
            JsonNode eventNode = root.get("event");
            if (eventNode == null || eventNode.isNull()) {
                log.warn("WS", "Ignoring message without 'event' field: {}", message);
                return;
            }
            String event = eventNode.asText();
            for (PatternHandler ph : handlers) {
                if (ph.pattern.matcher(event).matches()) {
                    ph.handler.accept(message);
                    log.info("WS", "Handling event {" + ph.pattern + ": " + message + "}");
                }
            }
        } catch (Exception e) {
            log.error("WS", "Failed to parse WebSocket message: {}", e);
        }
    }
}