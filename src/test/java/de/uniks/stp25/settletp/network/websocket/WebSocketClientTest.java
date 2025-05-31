package de.uniks.stp25.settletp.network.websocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.CustomObjectMapper;
import io.reactivex.rxjava3.observers.TestObserver;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class WebSocketClientTest {

    WebSocket webSocket = mock(WebSocket.class);
    CustomObjectMapper objectMapper = mock(CustomObjectMapper.class);
    WebSocketClient client;

    @AfterEach
    void clearSysProp() {
        System.clearProperty("testfx.headless");
    }

    @Test
    void testListen_skipsInHeadlessMode() {
        // Arrange
        System.setProperty("testfx.headless", "true");
        client = new WebSocketClient();
        client.objectMapper = objectMapper;
        client.webSocket = webSocket;

        // Act
        TestObserver<Event<String>> testObserver = client.listen("foo.*", String.class).test();

        // Assert
        testObserver.assertNoValues();
        testObserver.assertNotComplete(); // Observable.never() never completes
        verifyNoInteractions(webSocket);
    }

    @Test
    void testListen_messageReceivesEvent() throws Exception {
        client = new WebSocketClient();
        client.objectMapper = objectMapper;
        client.webSocket = webSocket;

        // Arrange message and JSON
        ObjectMapper realMapper = new ObjectMapper();
        String json = "{\"event\":\"test.created\",\"data\":\"payload\"}";

        when(objectMapper.get()).thenReturn(realMapper);

        ArgumentCaptor<Consumer<String>> handlerCaptor = ArgumentCaptor.forClass(Consumer.class);

        // Act
        TestObserver<Event<String>> testObserver = client.listen("test.*", String.class).test();

        // Simulate WebSocket handler registration
        verify(webSocket).addMessageHandler(eq("test.*"), handlerCaptor.capture());
        verify(webSocket).subscribeTo("test.*");

        // Send message
        handlerCaptor.getValue().accept(json);

        // Assert
        Event<String> event = testObserver.values().get(0);
        assertEquals("test.created", event.event());
        assertEquals("payload", event.data());

        testObserver.dispose(); // cancel subscription
    }

    @Test
    void testListen_messageWithoutEventIsIgnored() throws Exception {
        // Unbedingt explizit auf false setzen!
        System.setProperty("testfx.headless", "false");

        client = new WebSocketClient();
        client.objectMapper = objectMapper;
        client.webSocket = webSocket;

        ObjectMapper realMapper = new ObjectMapper();
        String json = "{\"data\":\"payload\"}"; // no 'event' field

        when(objectMapper.get()).thenReturn(realMapper);

        ArgumentCaptor<Consumer<String>> handlerCaptor = ArgumentCaptor.forClass(Consumer.class);

        // Act
        TestObserver<Event<String>> testObserver = client.listen("foo.*", String.class).test();
        verify(webSocket).addMessageHandler(eq("foo.*"), handlerCaptor.capture());
        verify(webSocket).subscribeTo("foo.*");

        // Send message
        handlerCaptor.getValue().accept(json);

        // Assert: No event emitted
        testObserver.assertNoValues();
    }

    @Test
    void testListen_messageWithEventButNullData() throws Exception {
        client = new WebSocketClient();
        client.objectMapper = objectMapper;
        client.webSocket = webSocket;

        ObjectMapper realMapper = new ObjectMapper();
        String json = "{\"event\":\"event.updated\",\"data\":null}"; // data is null

        when(objectMapper.get()).thenReturn(realMapper);

        ArgumentCaptor<Consumer<String>> handlerCaptor = ArgumentCaptor.forClass(Consumer.class);

        // Act
        TestObserver<Event<String>> testObserver = client.listen("bar.*", String.class).test();
        verify(webSocket).addMessageHandler(eq("bar.*"), handlerCaptor.capture());
        verify(webSocket).subscribeTo("bar.*");

        // Send message
        handlerCaptor.getValue().accept(json);

        // Assert
        Event<String> event = testObserver.values().get(0);
        assertEquals("event.updated", event.event());
        assertNull(event.data());
    }

    @Test
    void testListen_messageDeserializationFails() throws Exception {
        client = new WebSocketClient();
        client.objectMapper = objectMapper;
        client.webSocket = webSocket;

        when(objectMapper.get()).thenThrow(new RuntimeException("fail!"));

        ArgumentCaptor<Consumer<String>> handlerCaptor = ArgumentCaptor.forClass(Consumer.class);

        // Act
        TestObserver<Event<String>> testObserver = client.listen("fail.*", String.class).test();
        verify(webSocket).addMessageHandler(eq("fail.*"), handlerCaptor.capture());
        verify(webSocket).subscribeTo("fail.*");

        // Send message
        handlerCaptor.getValue().accept("bad json");

        // Assert
        testObserver.assertError(Throwable.class);
    }
}