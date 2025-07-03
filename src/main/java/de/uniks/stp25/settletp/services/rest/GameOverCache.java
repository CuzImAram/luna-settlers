package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.property.ObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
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

    private final ObservableMap<String, User> users = FXCollections.observableHashMap();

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

                            logger.info("GOC", "Init player in game over cache");
                        })
        );
        populateUsersFromPlayers();
    }

    /**
     * Populates the users map with User objects for all players in the current game.
     */
    private void populateUsersFromPlayers() {
        this.subscriber.subscribe(
                this.userService.getUsers()
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                userEvent -> {
                                    userEvent.stream()
                                            .filter(u -> players.stream()
                                                    .anyMatch(p -> p.userId().equals(u._id())))
                                            .forEach(u -> this.users.put(u._id(), u));

                                    players.stream()
                                            .map(Player::userId)
                                            .filter(id -> !users.containsKey(id) || users.get(id) == null)
                                            .forEach(missingId -> this.subscriber.subscribe(
                                                    this.userService.getUserById(missingId)
                                                            .observeOn(FulibFxApp.FX_SCHEDULER)
                                                            .subscribe(single -> users.put(single._id(), single),
                                                                    throwable -> logger.error(
                                                                            "GOC", "Failed to fetch missing user {}", missingId,
                                                                            throwable))
                                            ));

                                    logger.info("GOC", "Init Users in game over cache ({} / {} players)",
                                            users.size(), players.size());
                                }
                        )
        );
    }

    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    public ObservableList<Player> getPlayers() {
        return players;
    }

    public void getSortedPlayers() {

    }

    public ObjectProperty<State> getState() {
        return state;
    }

    public String getGameId() {
        return gameId;
    }

    public ObservableMap<String, User> getUsers() {
        return users;
    }

    public void clean() {
        gameId = null;
        state = null;
        players.clear();
        users.clear();
        buildings.clear();
        subscriber.dispose();
    }
}
