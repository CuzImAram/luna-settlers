package de.uniks.stp25.settletp.network.websocket;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import java.util.regex.*;
import org.junit.jupiter.api.*;

class MessagesDispatcherTest {

    private MessageDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new MessageDispatcher();
    }


    @Test
    void testHandlerNotCalledIfPatternDoesNotMatch() {
        AtomicBoolean called = new AtomicBoolean(false);
        dispatcher.addHandler(Pattern.compile("other\\.event"), m -> called.set(true));

        String eventMessage = new ObjectMapper().createObjectNode()
            .put("event", "games.created")
            .toString();

        dispatcher.onMessage(eventMessage);

        assertFalse(called.get());
    }

    @Test
    void testRemoveHandler() {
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
    void testMultipleHandlersMatch() {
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
            assertNotEquals(new Object(), h1);
        } catch (Exception e) {
            fail("PatternHandler equals/hashCode test failed: " + e.getMessage());
        }
    }
}