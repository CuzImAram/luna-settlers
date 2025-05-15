package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

/**
 * Caches and maintains a list of all users, syncing with server via REST and WebSocket.
 */
@Singleton
public class UserCache {

    /**
     * Observable list of users, kept up-to-date.
     */
    public final ObservableList<User> users = FXCollections.observableArrayList();
    // Signals when the initial load has completed
    private final javafx.beans.property.BooleanProperty initialized = new javafx.beans.property.SimpleBooleanProperty(
        false);

    /**
     * Property indicating completion of initial user load
     */
    public javafx.beans.property.ReadOnlyBooleanProperty initializedProperty() {
        return initialized;
    }

    @Inject
    public UserService userService;

    @Inject
    public WebSocketClient webSocketClient;

    @Inject
    public Subscriber subscriber;

    /**
     * Initializes the cache: loads all users and subscribes to user events.
     */
    @Inject
    public UserCache() {
    }

    @Inject
    public void init() {
        // Initial load
        Disposable d1 = userService.getUsers()
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                users::setAll,
                err -> System.err.println("Error loading users: " + err),
                () -> initialized.set(true)
            );
        subscriber.subscribe(d1);
        // WebSocket sync
        Disposable d2 = webSocketClient.listen("users.*.*", User.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::handleEvent, err -> System.err.println("User WS error: " + err));
        subscriber.subscribe(d2);
    }

    private void handleEvent(Event<User> evt) {
        String evtName = evt.event;
        User u = evt.data;
        if (evtName.endsWith(".created")) {
            users.add(u);
        } else if (evtName.endsWith(".updated")) {
            for (int i = 0; i < users.size(); i++) {
                if (users.get(i)._id().equals(u._id())) {
                    users.set(i, u);
                    return;
                }
            }
        } else if (evtName.endsWith(".deleted")) {
            users.removeIf(x -> x._id().equals(u._id()));
        }
    }
}