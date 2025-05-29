package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import io.reactivex.rxjava3.core.Observable;
import org.fulib.fx.controller.Subscriber;

/**
 * Concrete {@link GenericValueCache} implementation for the {@link Game} entity. Keeps the
 * referenced game up-to-date via WebSocket events (<code>games.&lt;id&gt;.updated</code> and
 * <code>games.&lt;id&gt;.deleted</code>).
 */
public class GameCache extends GenericValueCache<Game> {

    /**
     * Creates and initialises the cache with the already available game instance.
     */
    public GameCache(Game initialGame, Subscriber subscriber, WebSocketBus webSocketBus,
        Observable<Event<Game>> webSocketEvents) {
        init(initialGame, subscriber, webSocketBus, webSocketEvents);
    }

    @Override
    protected String getWsPattern() {
        return "games." + get()._id() + ".*"; // listen for .updated and .deleted
    }

    @Override
    protected Class<Game> getType() {
        return Game.class;
    }

    @Override
    protected void onWsEvent(Event<Game> evt) {
        if (evt.event.endsWith(".deleted")) {
            // If the game itself was deleted, we simply set null so that interested parties can
            // react (e.g. navigate back to lobby).
            set(null);
        } else {
            set(evt.data);
        }
    }
}
