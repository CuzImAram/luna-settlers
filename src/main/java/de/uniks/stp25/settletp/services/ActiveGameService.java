package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.*;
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
    @Inject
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
        activeGameCache.getCurrentMove().addListener((obs, oldValue, newValue )-> {

            if (Objects.equals(oldValue, newValue) || newValue == null || newValue.roll() == 0) {
                log.info("AGS", "Ignored redundant change newValue.roll(): {}, oldValue.roll(): {}", newValue != null ?  newValue.roll() : null, oldValue.roll());
                return;
            }

            log.info("AGS", "Triggered!");
            log.info("AGS", "oldValue: {}", oldValue != null ? oldValue.roll() : "null");
            log.info("AGS", "newValue: {}", newValue.roll());
            EventUtil rollEvt = new EventUtil(
                "dice-trigger",
                "rollValue", newValue.roll()
            );
            eventDispatcher.emit(rollEvt.getEvent());
        });
        activeGameCache.getCurrentMove().addListener((observable, oldValue, newValue) -> {
            EventUtil moveEvent = new EventUtil(
                    "eventlog-update",
                    "gameId", activeGameCache.getGameId(),
                    "move", newValue,
                    "userId", currentUserId
            );
            this.eventDispatcher.emit(moveEvent.getEvent());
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
        // Only validate roads here
        if (buildingType != BuildingEnum.ROAD) {
            return false;
        }

        // Only the current player's existing pieces are relevant for adjacency checks
        String ownPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        /* ----------------------------------------------------------------------
         * 1. Determine the two canonical vertex keys (x,y,z|side) that represent
         *    the endpoints of the candidate road.  Canonical vertex sides are
         *    always 0 or 6 so they match the representation used by
         *    ActiveGameCache and InGameController.
         * ---------------------------------------------------------------------- */

        record Vertex(int x, int y, int z, int side) {
            String key() {
                return x + "," + y + "," + z + "|" + side;
            }
        }

        // Helper that converts an arbitrary vertex (even side value) into its canonical form
        java.util.function.Function<Vertex, Vertex> toCanonical = v -> {
            int sx = v.x;
            int sy = v.y;
            int sz = v.z;
            int sSide = Math.floorMod(v.side, 12);

            switch (sSide) {
                case 0, 6 -> {
                    return v;
                }
                case 2 -> {
                    int nx = sx + 1;
                    int nz = sz - 1;
                    int ny = -nx - nz;
                    return new Vertex(nx, ny, nz, 6);
                }
                case 4 -> {
                    int nx = sx;
                    int nz = sz + 1;
                    int ny = -nx - nz;
                    return new Vertex(nx, ny, nz, 0);
                }
                case 8 -> {
                    int nx = sx - 1;
                    int nz = sz + 1;
                    int ny = -nx - nz;
                    return new Vertex(nx, ny, nz, 0);
                }
                case 10 -> {
                    int nx = sx;
                    int nz = sz - 1;
                    int ny = -nx - nz;
                    return new Vertex(nx, ny, nz, 6);
                }
                default -> {
                    // Illegal corner side (odd values are edges) – should never happen
                    return v;
                }
            }
        };

        // Determine endpoints depending on the road side (3,7,11)
        java.util.List<Vertex> endpoints = switch (Math.floorMod(side, 12)) {
            case 3 -> {
                // Between corners 10 and 2
                // corner 10 (canonical neighbour q,r-1 side 6)
                int v1x = x;
                int v1z = z - 1;
                int v1y = -v1x - v1z;
                // corner 2 (canonical neighbour q+1,r-1 side 6)
                int v2x = x + 1;
                int v2z = z - 1;
                int v2y = -v2x - v2z;
                yield java.util.List.of(
                    new Vertex(v1x, v1y, v1z, 6),
                    new Vertex(v2x, v2y, v2z, 6)
                );
            }
            case 7 -> {
                // Between corners 6 and 10
                // corner 6 (canonical same hex side 6)
                int v1x = x;
                int v1z = z;
                int v1y = -v1x - v1z;
                // corner 10 (canonical neighbour q, r-1 side 6)
                int v2x = x;
                int v2z = z - 1;
                int v2y = -v2x - v2z;
                yield java.util.List.of(
                    new Vertex(v1x, v1y, v1z, 6),
                    new Vertex(v2x, v2y, v2z, 6)
                );
            }
            case 11 -> {
                // Between corners 2 and 6
                // corner 2 (canonical neighbour q+1,r-1 side 6)
                int v1x = x + 1;
                int v1z = z - 1;
                int v1y = -v1x - v1z;
                // corner 6 (canonical same hex side 6)
                int v2x = x;
                int v2z = z;
                int v2y = -v2x - v2z;
                yield java.util.List.of(
                    new Vertex(v1x, v1y, v1z, 6),
                    new Vertex(v2x, v2y, v2z, 6)
                );
            }
            default -> java.util.List.of(); // invalid side value
        };

        // Canonicalise endpoints to guarantee side 0/6 representation
        java.util.Set<String> endpointKeys = new java.util.HashSet<>(2);
        for (Vertex v : endpoints) {
            endpointKeys.add(toCanonical.apply(v).key());
        }

        /* ------------------------------------------------------------------
         * 2. Iterate over the current player's existing buildings.  Placement
         *    is valid if one of the following holds:
         *      • A settlement / city occupies one of the endpoints.
         *      • Another own road shares an endpoint with the candidate road.
         * ------------------------------------------------------------------ */

        for (Building b : activeGameCache.getBuildings()) {
            if (!ownPlayerId.equals(b.owner())) {
                continue; // ignore other players
            }

            if (b.type() == BuildingEnum.ROAD) {
                // For roads compare their endpoints with ours
                java.util.List<Vertex> otherEndpoints = switch (Math.floorMod(b.side(), 12)) {
                    case 3 -> {
                        int ox1 = b.x();
                        int oz1 = b.z() - 1;
                        int oy1 = -ox1 - oz1;
                        int ox2 = b.x() + 1;
                        int oz2 = b.z() - 1;
                        int oy2 = -ox2 - oz2;
                        yield java.util.List.of(new Vertex(ox1, oy1, oz1, 6), new Vertex(ox2, oy2, oz2, 6));
                    }
                    case 7 -> {
                        int ox1 = b.x();
                        int oz1 = b.z();
                        int oy1 = -ox1 - oz1;
                        int ox2 = b.x();
                        int oz2 = b.z() - 1;
                        int oy2 = -ox2 - oz2;
                        yield java.util.List.of(new Vertex(ox1, oy1, oz1, 6), new Vertex(ox2, oy2, oz2, 6));
                    }
                    case 11 -> {
                        int ox1 = b.x() + 1;
                        int oz1 = b.z() - 1;
                        int oy1 = -ox1 - oz1;
                        int ox2 = b.x();
                        int oz2 = b.z();
                        int oy2 = -ox2 - oz2;
                        yield java.util.List.of(new Vertex(ox1, oy1, oz1, 6), new Vertex(ox2, oy2, oz2, 6));
                    }
                    default -> java.util.List.of();
                };

                for (Vertex ov : otherEndpoints) {
                    if (endpointKeys.contains(toCanonical.apply(ov).key())) {
                        return true; // adjacent to own road
                    }
                }

            } else { // Settlement / City
                Vertex canon = toCanonical.apply(new Vertex(b.x(), b.y(), b.z(), b.side()));
                if (endpointKeys.contains(canon.key())) {
                    return true; // adjacent to own settlement/city
                }
            }
            // Also allow directly if settlement/city and road matches one of its incident edges
            if (b.type() == BuildingEnum.SETTLEMENT || b.type() == BuildingEnum.CITY) {
                // Determine canonical vertex (side 0 or 6)
                int vSide = Math.floorMod(b.side(), 12);
                int vx = b.x();
                int vz = b.z();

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

                java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> adj =
                    de.uniks.stp25.settletp.util.HexGridUtil.enumerateRoadsAtVertex(vx, vz,
                        vSide);
                for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : adj) {
                    if (rk.x() == x && rk.y() == y && rk.z() == z && rk.side() == side) {
                        return true;
                    }
                }
            }
        }

        return false; // no adjacent own piece found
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
     * @param x     Cube X coord
     * @param y     Cube Y coord
     * @param z     Cube Z coord
     * @param side  REST side value (even) referring to the corner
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
                if (rk.x() == b.x() && rk.y() == b.y() && rk.z() == b.z() && rk.side() == b.side()) {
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
    }

    public Player getPlayerByID(String userId) {
        for (Player player: activeGameCache.getPlayers()) {
            if (userId.equals(player.userId())){
                return player;
            }
        }
        return null;
    }
}