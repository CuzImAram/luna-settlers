package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.AppLogger;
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
 * Generic cache for lists of entities of type T. Provides an initial load via REST and synchronizes
 * updates via WebSocket. Signals readiness via initializedProperty().
 */
@Singleton
public abstract class GenericCache<T> {

    public static final AppLogger log = AppLogger.of(GenericCache.class);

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
                err -> log.error("GC", "Error loading cache: " + err),
                () -> initialized.set(true)
            );
        subscriber.subscribe(restDisp);
        // WebSocket updates
        Disposable wsDisp = webSocketEvents
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::onWsEvent, err -> log.error("GC", "WS error: " + err));
        subscriber.subscribe(wsDisp);
    }

    /**
     * REST API call that returns all items.
     */
    protected abstract Observable<java.util.List<T>> getRestObservable();

    /**
     * Handle WebSocket event: .created, .updated, .deleted.
     */
    protected abstract void onWsEvent(Event<T> evt);
}