package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

/**
 * Maintains a single entity instance of type {@code T} and keeps it in sync with the server via
 * WebSocket events. Contrary to {@link GenericCache} the initial value is supplied by the caller –
 * typically the entity that has just been fetched or created through the REST API.
 * <p>
 * Usage pattern for a concrete implementation (for example a {@code Game}):
 * <pre>
 * {@code
 * @Singleton
 * public class GameCache extends GenericValueCache<Game> {
 *     @Inject
 *     public GameCache(@Assisted Game initial,
 *                       Subscriber subscriber,
 *                       WebSocketClient webSocketClient) {
 *         init(initial, subscriber, webSocketClient);
 *     }
 *     @Override protected String getWsPattern() {
 *         return "games." + get()._id() + ".updated";
 *     }
 *     @Override protected Class<Game> getType() { return Game.class; }
 *     @Override protected void onWsEvent(Event<Game> evt) {
 *         // simply replace with the new version
 *         set(evt.data);
 *     }
 * }
 * }</pre>
 * The base class already takes care of the threading (switching to the JavaFX scheduler) and the
 * disposal of the created subscription – you only need to declare the topic pattern, the class for
 * deserialization and how an incoming event should be merged into the local state.
 *
 * @param <T> Type of the maintained entity.
 */
@Singleton
public abstract class GenericValueCache<T> {

    /**
     * Holds the latest version of the entity. Can be observed/bound by JavaFX UI code.
     */
    public final ObjectProperty<T> item = new SimpleObjectProperty<>();

    private final BooleanProperty initialized = new SimpleBooleanProperty(false);

    /**
     * Allows external code to observe when the cache finished its initialisation. For this cache
     * the value switches to {@code true} immediately after
     * {@link #init(Object, Subscriber, WebSocketClient)} has been called.
     */
    public ReadOnlyBooleanProperty initializedProperty() {
        return initialized;
    }

    /**
     * Returns the currently cached entity.
     */
    public T get() {
        return item.get();
    }

    /**
     * Replaces the cached entity. Subclasses may call this when merging incoming WebSocket events.
     */
    protected void set(T newValue) {
        item.set(newValue);
    }

    /**
     * Initialises this cache with the already available entity and wires up WebSocket
     * synchronisation. Needs to be called exactly once by subclasses – preferably from the
     * constructor after all dependencies have been injected.
     */
    /**
     * Initializes this cache with the already available entity and wires up WebSocket
     * synchronization via the WebSocketBus. Should be called once by subclasses.
     *
     * @param initialValue initial cached value
     * @param subscriber   subscriber manages RxJava disposables
     * @param webSocketBus bus providing event streams
     */
    protected void init(T initialValue, Subscriber subscriber, WebSocketBus webSocketBus,
        Observable<Event<T>> webSocketEvents) {
        // store given value
        set(initialValue);
        initialized.set(true);

        // derive prefix from pattern (strip trailing wildcard)
        String pattern = getWsPattern();
        String prefix = pattern.endsWith(".*")
            ? pattern.substring(0, pattern.length() - 2)
            : pattern;
        // subscribe to updates via WebSocketBus for this entity
        Disposable wsDisp = webSocketEvents
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::onWsEvent, err -> System.err.println("WS error: " + err));
        subscriber.subscribe(wsDisp);
    }

    /**
     * The WebSocket pattern to subscribe to, e.g. {@code "games.<id>.updated"}. Implementations may
     * access {@link #get()} to build the pattern dynamically from the current entity.
     */
    protected abstract String getWsPattern();

    /**
     * The class of the maintained type (for JSON deserialisation).
     */
    protected abstract Class<T> getType();

    /**
     * Callback that is invoked for every WebSocket event received for the subscribed pattern.
     * Implementations decide how the incoming data is merged into the local state – the default
     * behaviour is often just {@code set(evt.data)}.
     */
    protected abstract void onWsEvent(Event<T> evt);
}
