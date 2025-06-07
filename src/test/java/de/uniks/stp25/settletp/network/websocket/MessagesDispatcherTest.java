package de.uniks.stp25.settletp.network.websocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessagesDispatcherTest {

    private MessageDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new MessageDispatcher();
    }

//    @Test
//    void testAddAndDispatchHandler() throws Exception {
//        AtomicReference<String> received = new AtomicReference<>(null);
//        Pattern pattern = Pattern.compile("games\\.created");
//
//        dispatcher.addHandler(pattern, received::set);
//
//        String eventMessage = new ObjectMapper().createObjectNode()
//            .put("event", "games.created")
//            .putObject("data").put("foo", "bar")
//            .toString();
//
//        dispatcher.onMessage(eventMessage);
//
//        assertNotNull(received.get());
//        assertTrue(received.get().contains("\"event\":\"games.created\""));
//    }

    @Test
    void testHandlerNotCalledIfPatternDoesNotMatch() throws Exception {
        AtomicBoolean called = new AtomicBoolean(false);
        dispatcher.addHandler(Pattern.compile("other\\.event"), m -> called.set(true));

        String eventMessage = new ObjectMapper().createObjectNode()
            .put("event", "games.created")
            .toString();

        dispatcher.onMessage(eventMessage);

        assertFalse(called.get());
    }

    @Test
    void testRemoveHandler() throws Exception {
        AtomicBoolean called = new AtomicBoolean(false);
        Consumer<String> handler = m -> called.set(true);

        dispatcher.addHandler(Pattern.compile("games\\.created"), handler);
        dispatcher.removeHandler(handler);

        String eventMessage = new ObjectMapper().createObjectNode()
            .put("event", "games.created")
            .toString();

        dispatcher.onMessage(eventMessage);
        assertFalse(called.get());
    }

    @Test
    void testDuplicateHandlerIgnored() {
        Pattern pattern = Pattern.compile("games\\.created");
        AtomicBoolean called = new AtomicBoolean(false);
        Consumer<String> handler = m -> called.set(true);

        dispatcher.addHandler(pattern, handler);
        dispatcher.addHandler(pattern, handler); // Should be ignored

        String eventMessage = "{\"event\":\"games.created\"}";
        dispatcher.onMessage(eventMessage);

        assertTrue(called.get());
    }

    @Test
    void testOnMessageWithoutEventField() {
        AtomicBoolean called = new AtomicBoolean(false);
        dispatcher.addHandler(Pattern.compile("games\\.created"), m -> called.set(true));

        String json = "{\"noevent\":\"foo\"}";
        dispatcher.onMessage(json);

        // Should not call the handler
        assertFalse(called.get());
    }

    @Test
    void testOnMessageInvalidJson() {
        // Should not throw, but log error
        dispatcher.onMessage("Not a JSON string");
        // If no exception occurs, test passes
    }

    @Test
    void testMultipleHandlersMatch() throws Exception {
        AtomicBoolean called1 = new AtomicBoolean(false);
        AtomicBoolean called2 = new AtomicBoolean(false);

        dispatcher.addHandler(Pattern.compile("games\\..*"), m -> called1.set(true));
        dispatcher.addHandler(Pattern.compile("games\\.created"), m -> called2.set(true));

        String eventMessage = new ObjectMapper().createObjectNode()
            .put("event", "games.created")
            .toString();

        dispatcher.onMessage(eventMessage);

        assertTrue(called1.get());
        assertTrue(called2.get());
    }

    @Test
    void testHandlerThrowsException() {
        dispatcher.addHandler(Pattern.compile("games\\.created"), m -> {
            throw new RuntimeException("Fail in handler");
        });

        // Should not crash the dispatcher itself
        String eventMessage = "{\"event\":\"games.created\"}";
        dispatcher.onMessage(eventMessage);
    }

    @Test
    void testPatternHandlerEqualsAndHashcode() {
        Pattern p1 = Pattern.compile("foo");
        Pattern p2 = Pattern.compile("foo");
        Consumer<String> handler = m -> {
        };
        // via reflection:
        try {
            Class<?> clz = Class.forName(
                "de.uniks.stp25.settletp.network.websocket.MessageDispatcher$PatternHandler");
            Object h1 = clz.getDeclaredConstructor(Pattern.class, Consumer.class)
                .newInstance(p1, handler);
            Object h2 = clz.getDeclaredConstructor(Pattern.class, Consumer.class)
                .newInstance(p2, handler);

            assertEquals(h1, h2);
            assertEquals(h1.hashCode(), h2.hashCode());
            assertNotEquals(h1, new Object());
        } catch (Exception e) {
            fail("PatternHandler equals/hashCode test failed: " + e.getMessage());
        }
    }
}