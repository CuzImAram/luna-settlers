package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.REST.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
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
    Subscriber subscriber;
    // _______ Fields ______________

    private String gameId = null;
    private Map map = null;
    private State state = null;

    // _______ ObservableLists _____

    private ObservableList<Player> players = FXCollections.observableArrayList();
    private ObservableList<Building> buildings = FXCollections.observableArrayList();

    @Inject
    public ActiveGameCache() {
    }


    public void setGameId(String gameId) {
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
                                    this.map = mapEvent;
                                }
                        )
        );
        setWebSocketConnection();
    }

    private void setWebSocketConnection(){
        subscriber.subscribe(
                this.webSocketBus.playerEvents(
                        playerEvent -> playerEvent.data != null
                                && playerEvent.data.gameId().equals(this.gameId)
                        )
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                playerEvent -> {
                                    logger.info("AGC", "got playerEvent " + playerEvent.event);
                                    if (playerEvent.event.endsWith("created")){
                                        players.add(playerEvent.data);
                                    }
                                    if(playerEvent.event.endsWith("updated")){
                                        players.removeIf(player -> player.equals(playerEvent.data));
                                        players.add(playerEvent.data);
                                    }
                                    if(playerEvent.event.endsWith("deleted")){
                                        players.removeIf(player -> player.equals(playerEvent.data));
                                    }
                                }
                        )
        );

        subscriber.subscribe(
                this.webSocketBus.stateEvents(
                        stateEvent -> stateEvent.data != null &&
                                stateEvent.data.gameID().equals(this.gameId)
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                        stateEvent -> {
                        }
                )
        );
    }

    private void clean() {
        gameId = null;
        map = null;
        state = null;
        players.clear();
        buildings.clear();
        subscriber.dispose();
    }
}
