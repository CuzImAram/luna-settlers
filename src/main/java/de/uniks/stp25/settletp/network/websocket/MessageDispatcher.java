package de.uniks.stp25.settletp.network.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.uniks.stp25.settletp.util.AppLogger;
import jakarta.websocket.MessageHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class MessageDispatcher implements MessageHandler.Whole<String> {

    public static final AppLogger log = AppLogger.of(MessageDispatcher.class);

    private static class PatternHandler {

        Pattern pattern;
        Consumer<String> handler;

        PatternHandler(Pattern pattern, Consumer<String> handler) {
            this.pattern = pattern;
            this.handler = handler;
        }
    }

    private final List<PatternHandler> handlers = new ArrayList<>();

    public void addHandler(Pattern pattern, Consumer<String> handler) {
        handlers.add(new PatternHandler(pattern, handler));
    }

    public void removeHandler(Consumer<String> handler) {
        handlers.removeIf(ph -> ph.handler.equals(handler));
    }

    @Override
    public void onMessage(String message) {
        log.debug("WS", "Received WebSocket message: {}", message);
        try {
            JsonNode root = new ObjectMapper().readTree(message);
            String event = root.get("event").asText();
            for (PatternHandler ph : handlers) {
                if (ph.pattern.matcher(event).matches()) {
                    ph.handler.accept(message);
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Failed to dispatch WebSocket message: " + e.getMessage());
        }
    }
}