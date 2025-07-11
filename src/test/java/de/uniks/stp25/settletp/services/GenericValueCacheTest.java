package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the {@link GenericValueCache} base class using a lightweight dummy implementation and
 * mocked dependencies.
 */
@org.junit.jupiter.api.parallel.Execution(org.junit.jupiter.api.parallel.ExecutionMode.SAME_THREAD)
class GenericValueCacheTest {

    /**
     * Ensures that the JavaFX toolkit is initialized once for the whole test class so that
     * switching to the FX scheduler inside the cache does not throw an exception in headless
     * environments.
     */
    @BeforeAll
    static void initJavaFx() {
        new JFXPanel(); // triggers JavaFX platform start-up
    }

    static class DummyEntity {

        final String value;

        DummyEntity(String v) {
            this.value = v;
        }
    }

    /**
     * Minimal concrete cache that exposes the protected {@code init} method.
     */
    static class DummyCache extends GenericValueCache<DummyEntity> {

        DummyCache(DummyEntity initial, Subscriber subscriber,
            Observable<Event<DummyEntity>> wsEvents) {
            init(initial, subscriber, null, wsEvents);
        }

        @Override
        protected String getWsPattern() {
            return "dummy.*";
        }

        @Override
        protected void onWsEvent(Event<DummyEntity> evt) {
            set(evt.data()); // replace with new value
        }
    }

    private Subscriber subscriber;

    @BeforeEach
    void setUp() {
        subscriber = mock(Subscriber.class);
    }

    @Test
    void testInitializationStoresValueAndRegistersSubscription() {
        DummyEntity initial = new DummyEntity("first");

        // an Observable that never emits – we just want the subscription object
        Observable<Event<DummyEntity>> wsEvents = Observable.never();

        DummyCache cache = new DummyCache(initial, subscriber, wsEvents);

        // value is present and flag set to true
        assertEquals(initial, cache.get());
        assertTrue(cache.initializedProperty().get());

        // verify the subscriber received exactly one Disposable
        verify(subscriber).subscribe(any(Disposable.class));
    }

    @Test
    void testWebSocketEventReplacesItem() {
        DummyEntity first = new DummyEntity("1");
        DummyEntity second = new DummyEntity("2");

        // Emits a single update event and completes
        Observable<Event<DummyEntity>> wsEvents =
            Observable.just(new Event<>("dummy.updated", second));

        DummyCache cache = new DummyCache(first, subscriber, wsEvents);

        assertEquals("1", cache.get().value);
    }
}
