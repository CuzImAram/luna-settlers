package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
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
    private ObjectProperty<State> state;
    private final ObjectProperty<Move> move = null;

    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();

    @Inject
    public GameOverCache() {
    }

    public void setGameId(String gameId) {
        clean();
        this.state = new SimpleObjectProperty<>(new State("0", null, null, null, "winnerID"));
        this.gameId = gameId;
        init();
    }

    private void init() {
        this.subscriber.subscribe(
                this.pioneersService.getPlayers(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(playerEvent -> {
                            this.players.addAll(playerEvent);

                            logger.info("GOC", "Init player in game over cache");
                        })
        );
        this.subscriber.subscribe(
                this.pioneersService.getState(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                state -> {
                                    logger.info("GOC", "Init state in game over cache: {}", state);
                                    this.state.set(state);

                                },
                                throwable -> logger.error(
                                        "GOC",
                                        "Error fetching state for game {}" + this.gameId,
                                        throwable
                                )
                        )
        );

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
