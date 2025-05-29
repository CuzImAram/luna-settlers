package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

/**
 * Generic cache for lists of entities of type T. Provides initial load via REST and synchronizes
 * updates via WebSocket. Signals readiness via initializedProperty().
 */
@Singleton
public abstract class GenericCache<T> {

    /**
     * The current items in the cache.
     */
    public final ObservableList<T> items = FXCollections.observableArrayList();

    private final BooleanProperty initialized = new SimpleBooleanProperty(false);

    /**
     * Observable that completes when the initial load finishes.
     */
    public ReadOnlyBooleanProperty initializedProperty() {
        return initialized;
    }

    /**
     * Initializes cache: loads REST list and subscribes WS.
     */
    /**
     * Initializes the cache with the given subscriptions.
     *
     * @param subscriber      Manages disposables
     * @param webSocketEvents Observable emitting WS events for this cache (already filtered)
     */
    public void init(Subscriber subscriber, Observable<Event<T>> webSocketEvents) {
        // Initial REST load
        Disposable restDisp = getRestObservable()
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                items::setAll,
                err -> System.err.println("Error loading cache: " + err),
                () -> initialized.set(true)
            );
        subscriber.subscribe(restDisp);
        // WebSocket updates
        Disposable wsDisp = webSocketEvents
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::onWsEvent, err -> System.err.println("WS error: " + err));
        subscriber.subscribe(wsDisp);
    }

    /**
     * REST API call that returns all items.
     */
    protected abstract Observable<java.util.List<T>> getRestObservable();

    /**
     * WebSocket subscription topic pattern, e.g. "users.*.*".
     */
    protected abstract String getWsPattern();

    /**
     * Class of the items for JSON deserialization.
     */
    protected abstract Class<T> getType();

    /**
     * Handle WebSocket event: .created, .updated, .deleted.
     */
    protected abstract void onWsEvent(Event<T> evt);
}