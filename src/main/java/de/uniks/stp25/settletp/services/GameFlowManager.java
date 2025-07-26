package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.cache.GameStatisticsCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import javafx.collections.ListChangeListener;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;

import static java.util.Collections.emptyMap;

/**
 * Manages game flow, expected moves, and game state transitions
 */
@Singleton
public class GameFlowManager {

    private static final AppLogger log = AppLogger.of(GameFlowManager.class);

    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    PioneersService pioneersService;
    @Inject
    GameStatisticsCache statisticsCache;
    @Inject
    EventDispatcher eventDispatcher;
    @Inject
    Subscriber subscriber;

    private ExpectedMove lastHandledMove = null;

    @Inject
    public GameFlowManager() {
    }

    /**
     * Initializes game flow listeners
     */
    public void initializeListeners() {
        activeGameCache.getExpectedMoves().addListener((ListChangeListener<ExpectedMove>) c -> {
            boolean changed = false;
            while (c.next()) {
                if (c.wasAdded() || c.wasReplaced()) {
                    changed = true;
                }
            }

            if (changed && !activeGameCache.getExpectedMoves().isEmpty()) {
                ExpectedMove first = activeGameCache.getExpectedMoves().getFirst();

                if (!first.equals(lastHandledMove)) {
                    lastHandledMove = first;
                    log.info("GFM", "Expected move changed: {}", first);
                    handleExpectedMoves(first);
                }
            }
        });

        activeGameCache.getMoves().addListener((ListChangeListener<Move>) c -> {
            while (c.next()) {
                if (c.wasAdded() && !c.getAddedSubList().isEmpty()) {
                    Move move = c.getAddedSubList().getFirst();
                    if (!move.action().equals("roll")) {
                        return;
                    }
                    EventUtil rollEvt = new EventUtil(
                        "dice-trigger",
                        "rollValue", move.roll()
                    );
                    eventDispatcher.emit(rollEvt.getEvent());
                    break;
                }
            }
        });

        activeGameCache.getCurrentMove().addListener((observable, oldValue, newValue) -> {
            EventUtil moveEvent = new EventUtil(
                "eventlog-update",
                "gameId", activeGameCache.getGameId(),
                "move", newValue,
                "userId", tokenProvider.getCurrentUser()._id()
            );
            eventDispatcher.emit(moveEvent.getEvent());
        });

        activeGameCache.getState()
            .addListener((observable, oldValue, newValue) -> getGameStateLabel());
    }

    /**
     * Handles expected moves based on the current game state and player.
     */
    void handleExpectedMoves(ExpectedMove expectedMove) {
        if (!expectedMove.players().contains(tokenProvider.getCurrentUser()._id())) {
            EventUtil event = new EventUtil("not-my-turn");
            eventDispatcher.emit(event.getEvent());
        } else {
            log.info("GFM", "Handling expected move: {}", expectedMove);
            String actionType = expectedMove.action();
            switch (actionType) {
                case "founding-roll" -> {
                    log.info("GFM", "Founding roll expected, rolling dice...");
                    handleNextFoundingEvent(expectedMove, "founding-roll");
                }
                case "founding-settlement-1" -> {
                    log.info("GFM", "Founding settlement step 1 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-settlement-1");
                }
                case "founding-settlement-2" -> {
                    log.info("GFM", "Founding settlement step 2 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-settlement-2");
                }
                case "founding-road-1" -> {
                    log.info("GFM", "Founding road step 1 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-road-1");
                }
                case "founding-road-2" -> {
                    log.info("GFM", "Founding road step 2 expected, handling...");
                    handleNextFoundingEvent(expectedMove, "founding-road-2");
                }
                case "roll" -> {
                    log.info("GFM", "Rolling dice expected, rolling...");
                    handleNextEvent("roll");
                }
                case "build" -> {
                    log.info("GFM", "Building expected, creating building...");
                    handleNextEvent("build");
                }
                case "drop" -> {
                    log.info("GFM", "Dropping expected, dropping resources...");
                    handleNextEvent("drop");
                    activeGameCache.getMoves().add(
                        new Move("0", "0", activeGameCache.getGameId(),
                            tokenProvider.getCurrentUser()._id(), "dropping", 0, null,
                            null, null, null, null));
                }
                case "rob" -> {
                    log.info("GFM", "Robbing expected, robbing...");
                    handleNextEvent("rob");
                }
                case "offer" -> {
                    log.info("GFM", "Trade offer expected, handling...");
                    if (activeGameCache.getCurrentMove().get().userId()
                        .equals(activeGameCache.getTradeOriginUserId().get())) {
                        handleNextEvent("offer");
                    }
                }
                case "accept" -> {
                    log.info("GFM", "Trade acceptance expected, handling...");
                    handleNextEvent("accept");
                }
            }
        }
    }

    private void handleNextEvent(String action) {
        EventUtil event = new EventUtil(
            action,
            Map.of("player", activeGameCache.getCurrentPlayerProperty().get())
        );
        eventDispatcher.emit(event.getEvent());
    }

    private void handleNextFoundingEvent(ExpectedMove expectedMove, String actionEvt) {
        EventUtil event = new EventUtil(
            actionEvt,
            "expectedMove", expectedMove
        );
        eventDispatcher.emit(event.getEvent());
    }

    /**
     * Returns a descriptive label of the current game state in the form of a map with keys "name"
     * (current player's name) and "action" (expected move).
     */
    public Map<String, String> getGameStateLabel() {
        State currentGameState = activeGameCache.getState().get();

        if (currentGameState == null
            || currentGameState.expectedMoves() == null
            || currentGameState.expectedMoves().isEmpty()
            || currentGameState.expectedMoves().getFirst().players() == null
            || currentGameState.expectedMoves().getFirst().players().isEmpty()) {
            return emptyMap();
        }

        String currentPlayerId = currentGameState.expectedMoves().getFirst().players().getFirst();
        User user = activeGameCache.getUsers().get(currentPlayerId);
        if (user == null) {
            return emptyMap();
        }

        Map<String, String> label = Map.of(
            "name", user.name(),
            "action", currentGameState.expectedMoves().getFirst().action()
        );

        EventUtil eventUtil = new EventUtil(
            "change-label",
            "gameId", activeGameCache.getGameId(),
            "state", label
        );
        eventDispatcher.emit(eventUtil.getEvent());
        activeGameCache.setGameStateLabelMap(label);
        return label;
    }

    /**
     * Sends a move to the server to roll the dice during the founding phase.
     */
    public void rollDiceForFounding() {
        subscriber.subscribe(
            pioneersService.move(
                activeGameCache.getGameId(),
                "founding-roll",
                null, null, null, null, null
            ).subscribe(
                move -> log.info("GFM", "Founding roll successful: {}", move),
                throwable -> log.error("GFM", "Error during founding roll: {}", throwable)
            )
        );
    }

    /**
     * Sends a move to the server to roll the dice.
     */
    public void rollDice() {
        subscriber.subscribe(
            pioneersService.move(
                activeGameCache.getGameId(),
                "roll",
                null, null, null, null, null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("GFM", "Dice rolled successfully: {}", move);
                    statisticsCache.incrementRounds();
                },
                throwable -> log.error("GFM", "Error rolling dice: {}", throwable)
            )
        );
    }

    /**
     * Sends a move to the server to finish the current player's turn.
     */
    public void finishTurn() {
        subscriber.subscribe(
            pioneersService.move(
                activeGameCache.getGameId(),
                "build",
                null, null, null, null, null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("GFM", "Turn finished successfully: {}", move),
                throwable -> log.error("GFM", "Error finishing turn: {}", throwable)
            )
        );
    }
}
