package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.collections.ListChangeListener;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class ActiveGameService {

    private static final AppLogger log = AppLogger.of(ActiveGameService.class);
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    Subscriber subscriber;
    // _______ Fields ______________
    EventDispatcher eventDispatcher = new EventDispatcher();
    String currentUserId = null;
    boolean gameInFoundingPhase = true;
    List<String> finishedFoundingSteps = new ArrayList<>();
    // _______ ObservableLists _____


    @Inject
    public ActiveGameService() {
    }


    public void init() {
        log.info("AGS", "Initializing ActiveGameService");
        currentUserId = tokenProvider.getCurrentUser()._id();
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            expectedMove(newValue);
        });
        activeGameCache.getExpectedMove().addListener((ListChangeListener<ExpectedMove>) c -> {
            log.info("AGS", "Found expected moves in active game");
            if (!activeGameCache.getExpectedMove().isEmpty()) {
                ExpectedMove first = activeGameCache.getExpectedMove().getFirst();
                handleExpectedMoves(first);
                log.info("AGS", "Expected move changed: {}", first);
            }
        });
        activeGameCache.getMove().addListener((observable, oldValue, newValue) -> {
            System.out.println(newValue);
        });
    }

    private void handleExpectedMoves(ExpectedMove expectedMove) {
        if (!expectedMove.players().contains(currentUserId)) {
            // Nicht mein Zug
            eventDispatcher.emit(new EventUtil("not-my-turn").getEvent());
            return;
        }
        String actionType = expectedMove.action();
        // Doppelte Gründungs-Schritte überspringen (rein durch HTTP/WS Duplikate)
        if (actionType.startsWith("founding-") && finishedFoundingSteps.contains(actionType)) {
            return;
        }
        log.info("AGS", "Handling expected move: {}", expectedMove);
        // Nach Handling verhindern wir weitere Duplikate
        if (actionType.startsWith("founding-")) {
            finishedFoundingSteps.add(actionType);
        }
        switch (actionType) {
            case "founding-roll" -> {
                log.info("AGS", "Founding roll expected, rolling dice...");
                handleNextFoundingEvent(expectedMove, "founding-roll");
            }
            case "founding-settlement-1" -> {
                log.info("AGS", "Founding settlement step 1 expected, handling...");
                handleNextFoundingEvent(expectedMove, "founding-settlement-1");
            }
            case "founding-settlement-2" -> {
                log.info("AGS", "Founding settlement step 2 expected, handling...");
                handleNextFoundingEvent(expectedMove, "founding-settlement-2");
            }
            case "founding-road-1" -> {
                log.info("AGS", "Founding road step 1 expected, handling...");
                handleNextFoundingEvent(expectedMove, "founding-road-1");
            }
            case "founding-road-2" -> {
                log.info("AGS", "Founding road step 2 expected, handling...");
                handleNextFoundingEvent(expectedMove, "founding-road-2");
            }
            case "roll" -> {
                // Nach Gründungsphase: hier startet normale Runde
                log.info("AGS", "Rolling dice expected, rolling...");
                handleNextEvent("roll");
                // Gründungs-Schritte zurücksetzen
                finishedFoundingSteps.clear();
            }
            case "build" -> {
                log.info("AGS", "Building expected, creating building...");
                handleNextEvent("build");
            }
        }

    }

    private void handleNextEvent(String action) {
        EventUtil event = new EventUtil(
            action,
            Map.of(
                "gameId", activeGameCache.getGameId(),
                "userId", currentUserId
            )
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    private void handleNextFoundingEvent(ExpectedMove expectedMove, String actionEvt) {
        EventUtil event = new EventUtil(
            actionEvt,
            Map.of(
                "expectedMove", expectedMove
            )
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    public void addDispatcher(Object listener) {
        eventDispatcher.register(listener);
    }

    public void createBuilding(String action, CreateBuildingDto building) {
        log.info("AGS", "Creating building with action: {}, building: {}", action, building);
        // Optimistic UI update: add a temporary building to the cache so the board updates
        // immediately. This is especially noticeable for roads that would otherwise only appear
        // once the server pushes the WebSocket update (which can be delayed until another move is
        // performed). We create a minimal Building record with a locally generated ID so it can
        // be replaced seamlessly by the authoritative update later.

        try {
            de.uniks.stp25.settletp.model.Building optimistic = new de.uniks.stp25.settletp.model.Building(
                (int) building.x(),
                (int) building.y(),
                (int) building.z(),
                "temp-" + java.util.UUID.randomUUID(),
                building.side(),
                building.type(),
                activeGameCache.getGameId(),
                tokenProvider.getCurrentUser() != null ? tokenProvider.getCurrentUser()._id() : null
            );
            activeGameCache.getBuildings().add(optimistic);
            // The subsequent WebSocket "created" event will arrive with the official ID and will
            // therefore replace this optimistic entry automatically via the cache's listener.
        } catch (Exception ex) {
            // Optimistic update failed – continue without it (UI will update on WS event)
            log.warn("AGS", "Unable to apply optimistic building update: {}", ex.getMessage());
        }

        this.pioneersService.move(
            this.activeGameCache.getGameId(),
            action,
            building
        ).blockingSubscribe(
            move -> {
                log.info("AGS", "Building created successfully");
                //Dialog.success("Building", "Building created successfully: {}", building);
            },
            throwable -> {
                log.error("AGS", "Error creating building: {}", throwable);
                Dialog.error(throwable, "Error creating building: " + building);
            }
        );
    }

    private void expectedMove(Move move) {
        EventUtil eventUtil = new EventUtil(
            "init",
            Map.of(
                "gameId", activeGameCache.getGameId(),
                "move", move,
                "userId", currentUserId
            )
        );
        eventDispatcher.emit(eventUtil.getEvent());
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

    // _______ Functions _____________

    public void rollDice() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                "roll",
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Dice rolled successfully: {}", move);
                },
                throwable -> {
                    log.error("AGS", "Error rolling dice: {}", throwable);
                }
            )
        );
    }

    public void finishTurn() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Turn finished successfully: {}", move);
                },
                throwable -> {
                    log.error("AGS", "Error finishing turn: {}", throwable);
                }
            )
        );
    }
}
