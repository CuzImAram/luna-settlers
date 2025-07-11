package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.services.annotation.OnEvent;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class EventDispatcherTest {

    static class Listener {
        final AtomicBoolean calledNoArg = new AtomicBoolean(false);
        final AtomicBoolean calledWithArg = new AtomicBoolean(false);

        @OnEvent("ping")
        public void onPing() {
            calledNoArg.set(true);
        }

        @OnEvent("data")
        public void onData(Map<String, Object> evt) {
            // verify map reference
            assertEquals("data", evt.get("type"));
            calledWithArg.set(true);
        }
    }

    @Test
    void testRegisterEmitAndUnregister() {
        EventDispatcher dispatcher = new EventDispatcher();
        Listener listener = new Listener();

        dispatcher.register(listener);

        // emit two events
        dispatcher.emit(Map.of("type", "ping"));
        dispatcher.emit(Map.of("type", "data"));

        assertTrue(listener.calledNoArg.get());
        assertTrue(listener.calledWithArg.get());

        // reset flags and unregister
        listener.calledNoArg.set(false);
        listener.calledWithArg.set(false);
        dispatcher.unregister(listener);

        dispatcher.emit(Map.of("type", "ping"));
        assertFalse(listener.calledNoArg.get());
    }
}

