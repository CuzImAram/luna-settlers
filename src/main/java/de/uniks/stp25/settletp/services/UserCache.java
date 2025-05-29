package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.controller.Subscriber;

/**
 * Caches and maintains a list of all users, syncing with server via REST and WebSocket.
 */
@Singleton
public class UserCache extends GenericCache<User> {

    /**
     * Alias to items from GenericCache
     */
    public final javafx.collections.ObservableList<User> users = items;

    @Inject
    public UserService userService;

    // subscriber and WebSocketClient are injected by GenericCache.init

    /**
     * Constructs and initializes the UserCache.
     *
     * @param userService REST service for users
     * @param subscriber  Rx subscriber manager
     */
    public UserCache(UserService userService, Subscriber subscriber,
        Observable<Event<User>> wsEvents) {
        this.userService = userService;
        // call GenericCache init
        init(subscriber, wsEvents);
    }

    @Override
    protected Observable<java.util.List<User>> getRestObservable() {
        return userService.getUsers();
    }

    @Override
    protected String getWsPattern() {
        return "users.*.*";
    }

    @Override
    protected Class<User> getType() {
        return User.class;
    }

    @Override
    protected void onWsEvent(Event<User> evt) {
        String evtName = evt.event;
        User u = evt.data;
        if (evtName.endsWith(".created")) {
            items.add(u);
        } else if (evtName.endsWith(".updated")) {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i)._id().equals(u._id())) {
                    items.set(i, u);
                    return;
                }
            }
        } else if (evtName.endsWith(".deleted")) {
            items.removeIf(x -> x._id().equals(u._id()));
        }
    }

    // Uses onWsEvent from GenericCache
}