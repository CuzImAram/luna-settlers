package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.property.ObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class GameOverCache {

    private static final AppLogger logger = AppLogger.of(GameOverCache.class);

    @Inject
    WebSocketBus webSocketBus;
    @Inject
    PioneersService pioneersService;
    @Inject
    UserService userService;
    @Inject
    Subscriber subscriber;
    @Inject
    ActiveGameCache activeGameCache;

    private String gameId = null;
    private ObjectProperty<State> state =  null;
    private final ObjectProperty<Move> move = null;

    private ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<User> users = FXCollections.observableArrayList();

    @Inject
    public GameOverCache() {}

    public void setGameId(String gameId) {
        clean();
        this.gameId = gameId;
        init();
    }

    private void init() {
        this.subscriber.subscribe(
                this.pioneersService.getPlayers(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(playerEvent -> {
                            this.players.addAll(playerEvent);

                            logger.info("GOC", "Initplayer in game over cache");
                        })
        );
        setUser();
    }

    private void setUser(){
        for (Player player : players) {
            userService.getUserById(player.userId())
                    .observeOn(FulibFxApp.FX_SCHEDULER)
                    .subscribe(
                            users::add,
                            Throwable::printStackTrace
                    );
        }
    }

    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    public ObservableList<Player> getPlayers() {
        return players;
    }

    public ObjectProperty<State> getState() {
        return state;
    }

    public String getGameId() {
        return gameId;
    }

    public void clean() {
        gameId = null;
        state = null;
        players.clear();
        buildings.clear();
        subscriber.dispose();
    }
}
