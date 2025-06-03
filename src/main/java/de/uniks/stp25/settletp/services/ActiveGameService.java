package de.uniks.stp25.settletp.services;


import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import javafx.beans.property.ObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class ActiveGameService {
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    // _______ Fields ______________
    // _______ ObservableLists _____


    @Inject
    public ActiveGameService() {
    }

    public void startGame(String gameId) {
        activeGameCache.setGameId(gameId);
    }

    public void rollDice(){
    }

    public void createBuilding(){}



}
