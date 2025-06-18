package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javafx.collections.ListChangeListener;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class ActiveGameService {
    // TODO: AGS und AGC auf Race conditions prüfen und mögliche Flags setzen
    // TODO: Testen der Validierung von Gebäude- und Straßenplatzierungen -> warten auf Map fixes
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
    @Inject
    EventDispatcher eventDispatcher;
    // _______ Fields ______________
    String currentUserId = null;
    boolean gameInFoundingPhase = true;
    List<String> finishedFoundingSteps = new ArrayList<>();

    private record NeighborCheck(int q, int r, int side) {

    }

    private ExpectedMove lastHandledMove = null;
    // _______ ObservableLists _____

    /**
     * Constructor for ActiveGameService. Injected by Dagger.
     */
    @Inject
    public ActiveGameService() {
    }

    /**
     * Initializes the ActiveGameService. Sets up listeners for game moves and expected moves.
     * Initializes resource records.
     */
    public void init() {
        log.info("AGS", "Initializing ActiveGameService");
        currentUserId = tokenProvider.getCurrentUser()._id();
        activeGameCache.getExpectedMove().addListener((ListChangeListener<ExpectedMove>) c -> {
            boolean changed = false;
            System.out.println("IAMM TRIGGERED!1212121212121212121212121");
            while (c.next()) {
                if (c.wasAdded() || c.wasReplaced()) {
                    changed = true;
                }
            }

            if (changed && !activeGameCache.getExpectedMove().isEmpty()) {
                ExpectedMove first = activeGameCache.getExpectedMove().getFirst();

                if (!first.equals(lastHandledMove)) {
                    lastHandledMove = first;

                    log.info("AGS", "Expected move changed: {}", first);

                    handleExpectedMoves(first);
                }
            }
        });
        activeGameCache.getMove().addListener((obs, oldValue, newValue )-> {

            if (Objects.equals(oldValue, newValue)) {
                System.out.println("Ignored redundant change");
                return;
            }

            System.out.println("Triggered!");
            System.out.println("oldValue: " + oldValue);
            System.out.println("newValue: " + newValue);
            EventUtil rollEvt = new EventUtil(
                "dice-trigger",
                "rollValue", newValue.roll()
            );
            eventDispatcher.emit(rollEvt.getEvent());
        });
    }

    // Handles expected moves based on the current game state and player.
    private void handleExpectedMoves(ExpectedMove expectedMove) {
        if (!expectedMove.players().contains(currentUserId)) {
            EventUtil event = new EventUtil(
                "not-my-turn"
            );
            eventDispatcher.emit(event.getEvent());
        } else {
            log.info("AGS", "Handling expected move: {}", expectedMove);
            String actionType = expectedMove.action();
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
                    log.info("AGS", "Rolling dice expected, rolling...");
                    handleNextEvent("roll");
                }
                case "build" -> {
                    log.info("AGS", "Building expected, creating building...");
                    handleNextEvent("build");
                }
            }
        }

    }

    // Emits an event for the next game action.
    private void handleNextEvent(String action) {
        EventUtil event = new EventUtil(
            action,
            Map.of(
                "player", activeGameCache.getCurrentPlayerProperty().get()
            )
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    // Emits an event for the next founding phase action.
    private void handleNextFoundingEvent(ExpectedMove expectedMove, String actionEvt) {
        EventUtil event = new EventUtil(
            actionEvt,
                "expectedMove", expectedMove
        );
        this.eventDispatcher.emit(event.getEvent());
    }

    /**
     * Registers a listener object with the event dispatcher.
     *
     * @param listener The listener object to register.
     */
    public void addDispatcher(Object listener) {
        eventDispatcher.register(listener);
    }

    /**
     * Sends a move to the server to create a building.
     *
     * @param action   The action type for the move.
     * @param building The DTO containing building information.
     */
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

    // Emits an event when a move is expected.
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

    /**
     * Sends a move to the server to roll the dice during the founding phase.
     */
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

    public Map<String, String> getGameStateLabel() {
        State currentGameState = activeGameCache.getState().get();
        String currentPlayerId = currentGameState.expectedMoves().getFirst().players().getFirst();
        String currentPlayerName = activeGameCache.getUsers().get(currentPlayerId).name();
        String currentAction = currentGameState.expectedMoves().getFirst().action();

        return Map.of(
            "name", currentPlayerName,
            "action", currentAction
        );
    }

    public boolean validateRoadPlacement(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        if (buildingType != BuildingEnum.ROAD) {
            return false;
        }

        int q = x;
        int r = z;

        List<NeighborCheck> neighborChecks = List.of(
            new NeighborCheck(q + 1, r - 1, side + 3),
            new NeighborCheck(q + 1, r, side + 4),  // +1 r, +3 side → +1 r = (r-1)+1
            new NeighborCheck(q + 1, r - 1, side + 4),  // reuse q+1, r-1 with +4
            new NeighborCheck(q, r + 1, side - 3),
            new NeighborCheck(q, r + 1, side + 8),  // -3 + 11 = +8
            new NeighborCheck(q + 1, r, side + 4)   // r+1 -1 = r → already done above
        );

        String ownPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        return activeGameCache.getBuildings().stream().anyMatch(building ->
            neighborChecks.stream().anyMatch(nc ->
                building.x() == nc.q() &&
                    building.z() == nc.r() &&
                    building.side() == (nc.side() % 6 + 6) % 6 && // normalize side
                    building.owner().equals(ownPlayerId)
            )
        );
    }

    public boolean validateBuildingPlacement(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        if (!(buildingType.equals(BuildingEnum.CITY) || buildingType.equals(
            BuildingEnum.SETTLEMENT))) {
            return false;
        }
        int q = x;
        int r = z;

        List<NeighborCheck> conflictingPositions = switch (side) {
            case 0 -> List.of(
                new NeighborCheck(q + 1, r - 2, 6),
                new NeighborCheck(q + 1, r - 1, 6),
                new NeighborCheck(q, r - 1, 6)
            );
            case 6 -> List.of(
                new NeighborCheck(q, r + 1, 0),
                new NeighborCheck(q - 1, r + 1, 0),
                new NeighborCheck(q - 1, r, 0)
            );
            default -> List.of(); // No conflicts for other sides
        };

        for (Building building : activeGameCache.getBuildings()) {
            for (NeighborCheck conflict : conflictingPositions) {
                if (building.x() == conflict.q() &&
                    building.z() == conflict.r() &&
                    building.side() == conflict.side()) {
                    return false;
                }
            }
        }

        return true;
    }

    // _______ Functions _____________

    /**
     * Sends a move to the server to create a building at the specified coordinates and side.
     *
     * @param x            The x-coordinate.
     * @param y            The y-coordinate.
     * @param z            The z-coordinate.
     * @param side         The side of the hex.
     * @param buildingType The type of building to create.
     */
    public void createBuilding(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        if (!validateBuildingPlacement(x, y, z, side, buildingType) && !buildingType.equals(
            BuildingEnum.ROAD)) {
            log.error("AGS",
                "Invalid building placement at coordinates: {}, {}, {}, side: {}, type: {}", x, y,
                z, side, buildingType);
            return;
        }
        subscriber.subscribe(
            this.pioneersService.move(
                    this.activeGameCache.getGameId(),
                    "build",
                    new CreateBuildingDto(x, y, z, side, buildingType
                    )
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    move -> {
                        log.info("AGS", "Building created successfully: {}", move);
                    },
                    throwable -> {
                        log.error("AGS", "Error creating building: {}", throwable);
                    }
                )
        );
    }

    /**
     * Sends a move to the server to roll the dice.
     */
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

    /**
     * Sends a move to the server to finish the current player's turn.
     */
    public void finishTurn() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                "build",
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

    /**
     * this method is for cleanup and disposal of this object
     */
    public void clean() {
        // TODO: do cleanup / this method is called by the burger menu while leaving a active match
    }
}