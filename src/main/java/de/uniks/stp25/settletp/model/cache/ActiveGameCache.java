package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import javafx.beans.property.ObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class ActiveGameCache {

    private static final AppLogger logger = AppLogger.of(ActiveGameCache.class);

    // _______ Injects _____________
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    PioneersService pioneersService;
    @Inject
    UserService userService;
    @Inject
    Subscriber subscriber;
    // _______ Fields ______________

    private String gameId = null;
    private ObjectProperty<Map> map = null;
    private ObjectProperty<State> state =  null;
    private final ObjectProperty<Move> move = null;
    // _______ ObservableLists _____

    private final ObservableList<Player> players = FXCollections.observableArrayList();
    private final ObservableList<Building> buildings = FXCollections.observableArrayList();
    private final ObservableList<ExpectedMove> expectedMove = FXCollections.observableArrayList();
    private final ObservableList<User> users = FXCollections.observableArrayList();


    @Inject
    public ActiveGameCache() {
    }

    /**
     * Active Game Cache setGameId
     * upon setting the gameId the entire cache gets reinited
     *
     * @param gameId the Id as a string
     */
    public void setGameId(String gameId) {
        clean();
        this.gameId = gameId;
        init();
    }

    private void init() {
        this.subscriber.subscribe(
                this.pioneersService.getPlayers(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                        playerEvent -> {
                            this.players.addAll(playerEvent);
                            logger.info("AGC", "Initplayer in active game cache");
                        }
                )
        );
        subscriber.subscribe(
                this.pioneersService.getMap(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                mapEvent -> {
                                    this.map.set(mapEvent);
                                }
                        )
        );
        subscriber.subscribe(
                this.pioneersService.getState(this.gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                stateEvent -> {
                                    this.state.set(stateEvent);
                                    this.expectedMove.addAll(stateEvent.expectedMoves());
                                }
                        )
        );
        setUser();
        setWebSocketConnection();
    }

    private void setUser() {
        for (Player player : players) {
            userService.getUserById(player.userId())
                    .observeOn(FulibFxApp.FX_SCHEDULER)
                    .subscribe(
                            users::add,
                            Throwable::printStackTrace
                    );
        }
    }

    private void setWebSocketConnection(){
        subscriber.subscribe(
                this.webSocketBus.playerEvents(
                        playerEvent -> playerEvent.data() != null
                                && playerEvent.data().gameId().equals(this.gameId)
                        )
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                playerEvent -> {
                                    logger.info("AGC", "got playerEvent " + playerEvent.event());
                                    if (playerEvent.event().endsWith("created")){
                                        players.add(playerEvent.data());
                                    }
                                    if(playerEvent.event().endsWith("updated")){
                                        players.removeIf(player -> player.equals(playerEvent.data()));
                                        players.add(playerEvent.data());
                                    }
                                    if(playerEvent.event().endsWith("deleted")){
                                        players.removeIf(player -> player.equals(playerEvent.data()));
                                    }
                                }
                        )
        );

        subscriber.subscribe(
                this.webSocketBus.buildingEvents(
                        buildingEvent ->
                                buildingEvent.data() != null &&
                                buildingEvent.event().contains(this.gameId))
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                buildingEvent -> {
                                    logger.info("AGC", "got buildingEvent " + buildingEvent.event());
                                    if (buildingEvent.event().endsWith("created")){
                                        buildings.add(buildingEvent.data());
                                    }
                                    if(buildingEvent.event().endsWith("updated")){
                                        buildings.removeIf(building -> building._id().equals(buildingEvent.data()._id()));
                                        buildings.add(buildingEvent.data());
                                    }
                                    if(buildingEvent.event().endsWith("deleted")){
                                        buildings.removeIf(building -> building._id().equals(buildingEvent.data()._id()));
                                    }
                                }
                        )
        );

        subscriber.subscribe(
                this.webSocketBus.mapEvents(
                        mapEvent -> mapEvent.data() != null &&
                                mapEvent.data().gameId().equals(this.gameId))
                            .observeOn(FulibFxApp.FX_SCHEDULER)
                            .subscribe(
                                    mapEvent -> {
                                        logger.info("AGC", "got mapEvent " + mapEvent.event());
                                        if (mapEvent.event().endsWith("created")){
                                            logger.warn("AGC", "got mapEvent " + mapEvent.event());
                                        }
                                        if(mapEvent.event().endsWith("updated")){
                                            logger.info("AGC", "got mapEvent " + mapEvent.event());
                                            this.map.set(mapEvent.data());
                                        }
                                        if(mapEvent.event().endsWith("deleted")){
                                            logger.warn("AGC", "got mapEvent " + mapEvent.event());
                                            this.map = null;
                                        }
                                    }
                            )
        );

        subscriber.subscribe(
                this.webSocketBus.stateEvents(
                        stateEvent -> stateEvent.data() != null &&
                                stateEvent.data().gameID().equals(this.gameId)
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                        stateEvent -> {
                            this.state.set(stateEvent.data());
                            this.expectedMove.clear();
                            this.expectedMove.addAll(stateEvent.data().expectedMoves());
                        }
                )
        );

        subscriber.subscribe(
                this.webSocketBus.moveEvents(
                        moveEvent -> moveEvent.data() != null &&
                                moveEvent.data().gameId().equals(this.gameId))
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                moveEvent -> {
                                    logger.info("AGC", "got moveEvent " + moveEvent.event());
                                    if (moveEvent.event().endsWith("created")){
                                        this.move.set(moveEvent.data());
                                    }
                                }
                        )
        );
    }

    public ObservableList<Building> getBuildings() {
        return buildings;
    }

    public ObservableList<ExpectedMove> getExpectedMove() {
        return expectedMove;
    }

    public ObservableList<Player> getPlayers() {
        return players;
    }

    public ObjectProperty<Map> getMap() {
        return map;
    }

    public ObjectProperty<Move> getMove() {
        return move;
    }

    public ObjectProperty<State> getState() {
        return state;
    }

    public String getGameId() {
        return gameId;
    }

    private void clean() {
        gameId = null;
        map = null;
        state = null;
        players.clear();
        buildings.clear();
        expectedMove.clear();
        subscriber.dispose();
    }
}
