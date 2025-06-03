package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.EventDispatcher;
import javafx.beans.Observable;
import javafx.collections.ListChangeListener;
import org.fulib.fx.annotation.event.OnInit;


import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.HashMap;
import java.util.Map;

@Singleton
public class ActiveGameService {
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    // _______ Fields ______________
    EventDispatcher eventDispatcher = new EventDispatcher();
    // _______ ObservableLists _____


    @Inject
    public ActiveGameService() {
    }

    @OnInit
    private void init() {
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            expectedMove(newValue);
        });
        activeGameCache.getExpectedMove().addListener(new ListChangeListener<ExpectedMove>() {
            @Override
            public void onChanged(Change<? extends ExpectedMove> c) {
                while (c.next()) {
                    for (ExpectedMove expectedMove : c.getAddedSubList()) {
                        handleExpectedMove(expectedMove);
                    }
                }
            }
        });
        handleInit();
    }

    private void handleInit(){
        Map<String, Object> event = new HashMap<>();
        event.put("type", "init");
        this.eventDispatcher.emit(event);
    }

    private void handleExpectedMove(ExpectedMove expectedMove) {
        if (expectedMove.action().equals("founding-roll")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-roll");
            this.eventDispatcher.emit(event);
        }
    }

    public void addDispatcher(Object listener){
        eventDispatcher.register(listener);
    }

    public void startGame(String gameId) {
        activeGameCache.setGameIDandInit(gameId);
    }

    public void makeMove(){
    }

    public void createBuilding(){
    }

    private void expectedMove(Move move){
        Map<String, Object> event = new HashMap<>();
        event.put("moveEvent", move);
        eventDispatcher.emit(event);
    }
}
