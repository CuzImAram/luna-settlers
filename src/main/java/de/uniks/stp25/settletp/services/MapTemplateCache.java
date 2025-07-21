package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.services.rest.UserService;
import io.reactivex.rxjava3.core.Observable;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.controller.Subscriber;

/**
 * Caches and maintains a list of all map templates, syncing with server via REST and WebSocket.
 */
@Singleton
public class MapTemplateCache extends GenericCache<MapTemplate> {

    /**
     * Alias to items from GenericCache
     */
    public final javafx.collections.ObservableList<MapTemplate> templates = items;

    @Inject
    public MapTemplatesService mapTemplatesService;

    // subscriber and WebSocketClient are injected by GenericCache.init

    /**
     * Constructs and initializes the UserCache.
     *
     * @param mapTemplatesService REST service for templates
     * @param subscriber  Rx subscriber manager
     */
    public MapTemplateCache(MapTemplatesService mapTemplatesService, Subscriber subscriber,
        Observable<Event<MapTemplate>> wsEvents) {
        this.mapTemplatesService = mapTemplatesService;
        // call GenericCache init
        init(subscriber, wsEvents);
    }

    @Override
    protected Observable<java.util.List<MapTemplate>> getRestObservable() {
        return mapTemplatesService.getMapTemplates();
    }

    @Override
    protected void onWsEvent(Event<MapTemplate> evt) {
        String evtName = evt.event();
        MapTemplate m = evt.data();
        if (evtName.endsWith(".created")) {
            items.add(m);
        } else if (evtName.endsWith(".updated")) {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i)._id().equals(m._id())) {
                    items.set(i, m);
                    return;
                }
            }
        } else if (evtName.endsWith(".deleted")) {
            items.removeIf(x -> x._id().equals(m._id()));
        }
    }

}