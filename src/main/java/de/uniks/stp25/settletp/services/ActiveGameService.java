package de.uniks.stp25.settletp.services;

import com.fasterxml.jackson.databind.ObjectReader;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import javafx.beans.Observable;
import javafx.collections.ListChangeListener;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;


import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.HashMap;
import java.util.Map;

@Singleton
public class ActiveGameService {
    private static final AppLogger log = AppLogger.of(ActiveGameService.class);
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    @Inject
    Subscriber subscriber;
    // _______ Fields ______________
    EventDispatcher eventDispatcher = new EventDispatcher();
    // _______ ObservableLists _____


    @Inject
    public ActiveGameService() {
    }

    public void init() {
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
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            System.out.println(newValue);
        });
    }

    private void handleExpectedMove(ExpectedMove expectedMove) {
        if (expectedMove.action().equals("founding-roll")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-roll");
            this.eventDispatcher.emit(event);
        }
        else if(expectedMove.action().equals("founding-settlement-1")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-settlement-1");
            this.eventDispatcher.emit(event);
        }
        else if(expectedMove.action().equals("founding-settlement-2")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-settlement-2");
            this.eventDispatcher.emit(event);
        }
        else if(expectedMove.action().equals("founding-road-1")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-road-1");
            this.eventDispatcher.emit(event);
        }
        else if(expectedMove.action().equals("founding-road-2")){
            Map<String, Object> event = new HashMap<>();
            event.put("type", "founding-road-2");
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

    public void createBuilding(CreateBuildingDto building) {
        subscriber.subscribe(
                this.pioneersService.move(
                        this.activeGameCache.getGameId(),
                        "founding-settlement-1",
                        building
                ).subscribe(
                        move -> {
                            log.info("AGS","Building created successfully");
                        },
                        throwable -> {
                            log.error("AGS","Error creating building: {}", throwable);
                        }
                )
        );
    }

    private void expectedMove(Move move){
        Map<String, Object> event = new HashMap<>();
        event.put("moveEvent", move);
        eventDispatcher.emit(event);
    }

    public void rollDiceForFounding() {
        subscriber.subscribe(
                this.pioneersService.move(
                        this.activeGameCache.getGameId(),
                        "founding-roll",
                        null
                ).subscribe(
                        move -> {
                            log.info("AGS", "Founding roll successful: {}", move);
                        },
                        throwable -> {
                            log.error("AGS", "Error during founding roll: {}", throwable);
                        }
                )
        );
    }
}
