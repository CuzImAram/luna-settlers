package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.testfx.util.WaitForAsyncUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

@org.junit.jupiter.api.parallel.Execution(org.junit.jupiter.api.parallel.ExecutionMode.SAME_THREAD)
class GenericCacheTest {

    @BeforeAll
    static void startJavaFx() {
        new JFXPanel();
    }

    static class DummyCache extends GenericCache<String> {
        final List<String> backing = new ArrayList<>();
        DummyCache(Subscriber sub, Observable<Event<String>> wsEvents) {
            init(sub, wsEvents);
        }

        @Override
        protected Observable<List<String>> getRestObservable() {
            return Observable.just(List.of("a", "b"));
        }

        @Override
        protected void onWsEvent(Event<String> evt) {
            switch (evt.event()) {
                case "created" -> items.add(evt.data());
                case "deleted" -> items.remove(evt.data());
            }
        }
    }

    @Test
    void testInitLoadsRestDataAndSignalsReady() {
        Subscriber sub = mock(Subscriber.class);
        // never emits → we only care about initial load
        DummyCache cache = new DummyCache(sub, Observable.never());

        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();
        assertTrue(cache.initializedProperty().get());
        assertIterableEquals(List.of("a", "b"), cache.items);
    }

    @Test
    void testWebSocketEventsModifyList() {
        Subscriber sub = mock(Subscriber.class);

        Observable<Event<String>> events = Observable.fromArray(
            new Event<>("created", "c"),
            new Event<>("deleted", "a")
        );

        DummyCache cache = new DummyCache(sub, events);
        WaitForAsyncUtils.waitForFxEvents();
        assertIterableEquals(List.of("b", "c"), cache.items);
    }
}
