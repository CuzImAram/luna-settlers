package de.uniks.stp25.settletp.util;

import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PatternMatchingHandler {

    private final Pattern pattern;
    private final Consumer<String> handler;

    public PatternMatchingHandler(String eventPattern, Consumer<String> handler) {
        String regex = eventPattern.replace(".", "\\.").replace("*", "[^.]+");
        this.pattern = Pattern.compile(regex);
        this.handler = handler;
    }

    public boolean matches(String eventName) {
        return pattern.matcher(eventName).matches();
    }

    public void handle(String jsonMessage) {
        handler.accept(jsonMessage);
    }
}
