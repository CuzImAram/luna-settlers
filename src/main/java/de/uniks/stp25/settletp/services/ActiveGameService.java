package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    public PioneersService pioneersService;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    Subscriber subscriber;
    @Inject
    EventDispatcher eventDispatcher;
    // _______ Fields ______________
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
    @Inject
    public void init() {
        log.info("AGS", "Initializing ActiveGameService");
        getGameStateLabel();
        activeGameCache.getExpectedMove().addListener((ListChangeListener<ExpectedMove>) c -> {
            boolean changed = false;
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
        activeGameCache.getMoves().addListener((ListChangeListener<Move>) c -> {

            while (c.next()) {
                if (c.wasAdded() && !c.getAddedSubList().isEmpty()) {
                    Move move = c.getAddedSubList().getFirst(); // First added move
                    if (!move.action().equals("roll")) {
                        return; // Skip if action is "roll"
                    }
                    System.out.println(move);
                    EventUtil rollEvt = new EventUtil(
                            "dice-trigger",
                            "rollValue", move.roll()
                    );
                    eventDispatcher.emit(rollEvt.getEvent());
                    break; // Only handle the first added move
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
            this.eventDispatcher.emit(moveEvent.getEvent());
        });
        activeGameCache.getState().addListener((observable, oldValue, newValue) -> {
            getGameStateLabel();
        });
        getGameStateLabel();

    }

    // Handles expected moves based on the current game state and player.
    private void handleExpectedMoves(ExpectedMove expectedMove) {
        if (!expectedMove.players().contains(tokenProvider.getCurrentUser()._id())) {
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

    public void removeDispatcher(Object listener) {
        eventDispatcher.unregister(listener);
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

    /**
     * Returns a descriptive label of the current game state in the form of a map with keys
     * "name" (current player’s name) and "action" (expected move).  If the data required to build
     * the label is not yet available an empty map is returned.  Whenever a non-empty label is
     * produced it is also stored in the ActiveGameCache so listeners can access it reactively.
     */
    public java.util.Map<String, String> getGameStateLabel() {
        State currentGameState = activeGameCache.getState().get();

        if (currentGameState == null
            || currentGameState.expectedMoves() == null
            || currentGameState.expectedMoves().isEmpty()
            || currentGameState.expectedMoves().getFirst().players() == null
            || currentGameState.expectedMoves().getFirst().players().isEmpty()) {
            return java.util.Collections.emptyMap();
        }

        String currentPlayerId = currentGameState.expectedMoves().getFirst().players().getFirst();
        User user = activeGameCache.getUsers().get(currentPlayerId);
        if (user == null) {
            return java.util.Collections.emptyMap();
        }

        java.util.Map<String, String> label = java.util.Map.of(
            "name", user.name(),
            "action", currentGameState.expectedMoves().getFirst().action()
        );


        EventUtil eventUtil = new EventUtil(
                "change-label",
                "gameId", activeGameCache.getGameId(),
                "state",label
        );
        this.eventDispatcher.emit(eventUtil.getEvent());
        activeGameCache.setGameStateLabelMap(label);
        return label;
    }

    public boolean validateRoadPlacement(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        // -----------------------  Simplified implementation  -----------------------

        // Only validate roads
        if (buildingType != BuildingEnum.ROAD) {
            return false;
        }

        // ------------------------------------------------------------------
        // 1.  Build side-agnostic coordinate sets so 0/6 difference vanishes
        // ------------------------------------------------------------------

        java.util.Set<String> candidate = endpointCoordSet(x, z, side);
        if (candidate.isEmpty()) {
            return false;
        }

        String myPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        java.util.Set<String> myRoadCoords = new java.util.HashSet<>();
        java.util.Set<String> mySettlementEdgeCoords = new java.util.HashSet<>();

        for (Building b : activeGameCache.getBuildings()) {
            if (b == null || !myPlayerId.equals(b.owner())) {
                continue;
            }

            if (b.type() == BuildingEnum.ROAD) {
                myRoadCoords.addAll(endpointCoordSet(b.x(), b.z(), b.side()));
            } else if (b.type() == BuildingEnum.SETTLEMENT || b.type() == BuildingEnum.CITY) {
                // collect coordinates of all incident edges to this settlement
                int vx = b.x();
                int vz = b.z();
                int vSide = Math.floorMod(b.side(), 12);

                // bring vertex into canonical 0/6 side so HexGridUtil works
                switch (vSide) {
                    case 2 -> {
                        vx = b.x() + 1;
                        vz = b.z() - 1;
                        vSide = 6;
                    }
                    case 4 -> {
                        vz = b.z() + 1;
                        vSide = 0;
                    }
                    case 8 -> {
                        vx = b.x() - 1;
                        vz = b.z() + 1;
                        vSide = 0;
                    }
                    case 10 -> {
                        vz = b.z() - 1;
                        vSide = 6;
                    }
                }

                for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk :
                    de.uniks.stp25.settletp.util.HexGridUtil.enumerateRoadsAtVertex(vx, vz,
                        vSide)) {
                    mySettlementEdgeCoords.addAll(endpointCoordSet(rk.x(), rk.z(), rk.side()));
                }
            }
        }

        // Placement rule
        return !java.util.Collections.disjoint(candidate, myRoadCoords)
            || !java.util.Collections.disjoint(candidate, mySettlementEdgeCoords);
    }

    // ---------------------------------------------------------------------
    //  Shared helper – canonical road endpoint computation (canonical side 0/6)
    // ---------------------------------------------------------------------

    public static Set<String> getRoadEndpointKeys(int x, int z, int side) {
        Set<String> result = new HashSet<>(2);
        int s = Math.floorMod(side, 12);

        switch (s) {
            case 3 -> {
                // "NE–SW" road: verbindet die NW- und NE-Ecken dieses Tiles
                addEndpoint(result, x, z - 1, /*canonicalSide=*/6);
                addEndpoint(result, x + 1, z - 1, /*canonicalSide=*/0);
            }
            case 7 -> {
                // "NW–SE" road: verbindet die SE-Ecke dieses Tiles mit der NW-Ecke des südlichen Nachbarn
                addEndpoint(result, x, z,     /*canonicalSide=*/6);
                addEndpoint(result, x, z + 1, /*canonicalSide=*/0);
            }
            case 11 -> {
                // "E–W" road: verbindet die West-Ecke dieses Tiles mit der Ost-Ecke des östlichen Nachbarn
                addEndpoint(result, x + 0, z + 0, /*canonicalSide=*/6);
                addEndpoint(result, x + 1, z + 0, /*canonicalSide=*/0);
            }
            default -> {
                // alle anderen Seiten sind in diesem Schema ungültig für Roads
            }
        }

        log.info("Road", "Endpoints for road at ({}, {}, side={}): {}", x, z, side, result);
        return result;
    }

    /**
     * Convenience helper to compute y aus x,z und fügt den Schlüssel "x,y,z|canonicalSide" zur
     * Menge hinzu.
     */
    private static void addEndpoint(Set<String> set, int x, int z, int canonicalSide) {
        int y = -x - z;
        set.add(x + "," + y + "," + z + "|" + canonicalSide);
    }

    // ---------------------------------------------------------------------
    //  Side-agnostic helpers used exclusively by validateRoadPlacement
    // ---------------------------------------------------------------------

    /**
     * Returns the plain cube-coordinate key “x,y,z” (no side)
     */
    private static String coordKey(int x, int z) {
        int y = -x - z;
        return x + "," + y + "," + z;
    }

    /**
     * Endpoints of a road as coordinate keys (no side).
     */
    private static java.util.Set<String> endpointCoordSet(int x, int z, int side) {
        java.util.Set<String> s = new java.util.HashSet<>(2);
        for (String k : getRoadEndpointKeys(x, z, side)) {
            int idx = k.indexOf('|');
            if (idx > 0) {
                s.add(k.substring(0, idx));
            }
        }
        return s;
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

    /**
     * Validates whether a settlement (or city) can be placed at the given vertex according to the
     * game rules.  During the founding phase only the distance rule (no adjacent settlement) is
     * checked.  Afterwards the vertex must additionally be connected to at least one of the current
     * player's own roads.
     *
     * @param x             Cube X coord
     * @param y             Cube Y coord
     * @param z             Cube Z coord
     * @param side          REST side value (even) referring to the corner
     * @param foundingPhase {@code true} if the initial setup phase is still in progress
     * @return {@code true} if placement is legal
     */
    public boolean validateSettlementPlacement(
        int x,
        int y,
        int z,
        int side,
        boolean foundingPhase
    ) {
        // 1) distance rule – check neighbouring vertices explicitly

        // Convert to canonical vertex (side 0 or 6) for neighbour enumeration
        int vx = x;
        int vz = z;
        int vSide = Math.floorMod(side, 12);
        switch (vSide) {
            case 2 -> {
                vx = x + 1;
                vz = z - 1;
                vSide = 6;
            }
            case 4 -> {
                vz = z + 1;
                vSide = 0;
            }
            case 8 -> {
                vx = x - 1;
                vz = z + 1;
                vSide = 0;
            }
            case 10 -> {
                vz = z - 1;
                vSide = 6;
            }
        }

        java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> neighbours =
            de.uniks.stp25.settletp.util.HexGridUtil.enumerateNeighbourVertices(vx, vz, vSide);

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.SETTLEMENT && b.type() != BuildingEnum.CITY) {
                continue;
            }

            // Canonicalise existing settlement vertex key for comparison
            int ex = b.x();
            int ez = b.z();
            int eSide = Math.floorMod(b.side(), 12);
            switch (eSide) {
                case 2 -> {
                    ex = b.x() + 1;
                    ez = b.z() - 1;
                    eSide = 6;
                }
                case 4 -> {
                    ez = b.z() + 1;
                    eSide = 0;
                }
                case 8 -> {
                    ex = b.x() - 1;
                    ez = b.z() + 1;
                    eSide = 0;
                }
                case 10 -> {
                    ez = b.z() - 1;
                    eSide = 6;
                }
            }

            for (de.uniks.stp25.settletp.util.HexGridUtil.VertexKey nv : neighbours) {
                if (nv.x() == ex && nv.z() == ez && nv.side() == eSide) {
                    return false; // adjacent settlement found
                }
            }
        }

        if (foundingPhase) {
            // No further conditions during setup
            return true;
        }

        // 2) Must connect to one of the current player's own roads
        String ownPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        // vx, vz, vSide already canonicalised earlier – reuse them

        java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> incident =
            de.uniks.stp25.settletp.util.HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.ROAD || !ownPlayerId.equals(b.owner())) {
                continue;
            }
            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : incident) {
                if (rk.x() == b.x() && rk.y() == b.y() && rk.z() == b.z()
                    && rk.side() == b.side()) {
                    return true; // connected to own road
                }
            }
        }

        return false;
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
        this.subscriber.dispose();
    }

    public Player getPlayerByID(String userId) {
        for (Player player : activeGameCache.getPlayers()) {
            if (userId.equals(player.userId())) {
                return player;
            }
        }
        return null;
    }
}