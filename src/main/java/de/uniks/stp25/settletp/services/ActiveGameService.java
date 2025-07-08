package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.Resources;

import static java.util.Collections.*;

import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import de.uniks.stp25.settletp.model.ExpectedMove;
import javafx.collections.ListChangeListener;

import static java.util.Collections.emptyMap;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.HexCorner;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.dto.RobDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import de.uniks.stp25.settletp.util.HexGridUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class ActiveGameService {

    // TODO: AGS und AGC auf Race conditions prüfen und mögliche Flags setzen
    // TODO: Testen der Validierung von Gebäude- und Straßenplatzierungen -> warten auf Map fixes
    private static final AppLogger log = AppLogger.of(ActiveGameService.class);
    @Inject
    public PioneersService pioneersService;
    // _______ Injects _____________
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    TokenProvider tokenProvider;
    private final ListChangeListener<Building> ownBuildingAddedListener = c -> {
        if (c.next() && c.wasAdded()) {
            c.getAddedSubList().forEach(b -> {
                if (b.owner().equals(tokenProvider.getCurrentUser()._id())) {
                    updateBestTradeRatio(b);
                }
            });
        }
    };
    private final ListChangeListener<Player> playerAddedListener = e -> {
        checkNewVictoryPoint();
        checkNewLongestRoad();
    };
    @Inject
    Subscriber subscriber;
    @Inject
    EventDispatcher eventDispatcher;
    // _______ Fields ______________
    boolean gameInFoundingPhase = true;
    List<String> finishedFoundingSteps = new ArrayList<>();
    private ExpectedMove lastHandledMove = null;
    // Snapshot of players allowed to react in current trade offer
    private final Set<String> reactingPlayerIdsSnapshot = new HashSet<>();
    // Snapshot of the initial trade offer resources
    private final Map<Resources, Integer> initialTradeOfferSnapshot = new HashMap<>();
    // Listener for reacting players list changes
    private ListChangeListener<String> reactingPlayersListListener;
    // Snapshot of the current victorypoints
    private final Map<String, Integer> victoryPointsSnapshot = new HashMap<>();
    //Snapshot of who got the longest Road
    private String longestRoad = null;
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

                    log.info("AGS", "Expected move changed: {}", first);

                    handleExpectedMoves(first);
                }
            }
        });
        // Listen for changes in the expectedMoves list to detect when the "offer" move’s player list shrinks
        this.activeGameCache.getExpectedMoves()
            .addListener((ListChangeListener<ExpectedMove>) change -> {
                while (change.next()) {
                    // when the offer move itself is removed or replaced…
                    if (change.wasRemoved() || change.wasReplaced()) {
                        // find the old “offer” move
                        ExpectedMove oldOffer = change.getRemoved().stream()
                            .filter(em -> "offer".equals(em.action()))
                            .findFirst().orElse(null);
                        // and the new one (if it was replaced)
                        ExpectedMove newOffer = this.activeGameCache.getExpectedMoves().stream()
                            .filter(em -> "offer".equals(em.action()))
                            .findFirst().orElse(null);

                        if (oldOffer != null && newOffer != null) {
                            // diff their player lists
                            Set<String> oldPlayers = new HashSet<>(oldOffer.players());
                            Set<String> newPlayers = new HashSet<>(newOffer.players());
                            oldPlayers.removeAll(newPlayers);
                            // any IDs left in oldPlayers have just reacted
                            oldPlayers.forEach(this::handleTradeReaction);
                        }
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
        activeGameCache.getState()
            .addListener((observable, oldValue, newValue) -> getGameStateLabel());
        getGameStateLabel();

        activeGameCache.getBuildings().addListener(ownBuildingAddedListener);
        activeGameCache.getPlayers().addListener(playerAddedListener);
    }

    public static Set<String> getRoadEndpointKeys(int x, int z, int side) {
        Set<String> result = new HashSet<>(2);
        int s = Math.floorMod(side, 12);

        switch (s) {
            case 3 -> {
                // "NE–SW" road: verbindet die NW- und NE-Ecken dieses Tiles
                addEndpoint(result, x + 1, z - 1, /*canonicalSide=*/6);
                addEndpoint(result, x, z + 1, /*canonicalSide=*/0);
            }
            case 7 -> {
                // "NW–SE" road: verbindet die SE-Ecke dieses Tiles mit der NW-Ecke des südlichen Nachbarn
                addEndpoint(result, x, z,     /*canonicalSide=*/6);
                addEndpoint(result, x - 1, z + 1, /*canonicalSide=*/0);
            }
            case 11 -> {
                // "E–W" road: verbindet die West-Ecke dieses Tiles mit der Ost-Ecke des östlichen Nachbarn
                addEndpoint(result, x, z - 1, /*canonicalSide=*/6);
                addEndpoint(result, x, z, /*canonicalSide=*/0);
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

    /**
     * Endpoints of a road as coordinate keys (no side).
     */
    static Set<String> endpointCoordSet(int x, int z, int side) {
        Set<String> s = new HashSet<>(2);
        for (String k : getRoadEndpointKeys(x, z, side)) {
            int idx = k.indexOf('|');
            if (idx > 0) {
                s.add(k.substring(0, idx));
            }
        }
        return s;
    }

    /**
     * calculate, how many connecting roads a player has
     */
    public int calculateLongestRoad(String userId) {
        HashSet<Set<String>> roads = new HashSet<>();
        HashSet<String> allEndpoints = new HashSet<String>();

        for (Building building : activeGameCache.getBuildings()) {
            if (building.owner().equals(userId) && building.type().equals(BuildingEnum.ROAD)) {
                Set<String> endPoints = getRoadEndpointKeys(building.x(), building.z(),
                    building.side());
                roads.add(endPoints);
                allEndpoints.addAll(endPoints);
            }
        }

        int longestRoadLength = 0;
        for (String endPoint : allEndpoints) {
            int length = longestRoadFromNode(endPoint, allEndpoints, roads, new HashSet<>());
            longestRoadLength = Math.max(length, longestRoadLength);
        }

        return longestRoadLength;
    }

    /**
     * calculate the longest path in a graph starting at a certain node. uses backtracking (dfs)
     */
    private int longestRoadFromNode(String start, HashSet<String> nodes, HashSet<Set<String>> edges,
        HashSet<Set<String>> visitedEdges) {
        int maxLength = 0;
        for (Set<String> edge : edges) {
            if (edge.stream().anyMatch(n -> n.equals(start)) && !visitedEdges.contains(edge)) {
                String secondNode = "";
                for (String node : edge) {
                    if (!node.equals(start)) {
                        secondNode = node;
                    }
                }
                visitedEdges.add(edge);
                int length = longestRoadFromNode(secondNode, nodes, edges, visitedEdges) + 1;
                maxLength = Math.max(maxLength, length);
                visitedEdges.remove(edge);
            }
        }
        return maxLength;
    }

    /**
     * Sends a message to the eventlog, if a player gains or loses a victorypoint
     */
    private void checkNewVictoryPoint() {
        ObservableList<Player> players = activeGameCache.getPlayers();
        if (victoryPointsSnapshot.isEmpty()) {
            for (Player player : players) {
                victoryPointsSnapshot.put(player.userId(), player.victoryPoints());
            }
        } else {
            for (Player player : players) {
                int difference =
                    player.victoryPoints() - victoryPointsSnapshot.get(player.userId());
                if (difference != 0) {
                    victoryPointsSnapshot.put(player.userId(), player.victoryPoints());
                    ObservableList<Move> moves = activeGameCache.getMoves();
                    moves.add(new Move((difference + ""), "42", activeGameCache.getGameId(),
                        tokenProvider.getCurrentUser()._id(), "victory-point", 0, null, null, null,
                        null));
                }
            }
        }
    }

    /**
     * Sends a message to the eventlog, if a player gains or loses the longest road
     */
    private void checkNewLongestRoad() {
        ObservableList<Player> players = activeGameCache.getPlayers();
        for (Player player : players) {
            if (player.userId().equals(longestRoad) && player.longestRoad() == 0) {
                longestRoad = null;
                ObservableList<Move> moves = activeGameCache.getMoves();
                moves.add(new Move("0", "42", activeGameCache.getGameId(),
                    tokenProvider.getCurrentUser()._id(), "longest-road", 0, null, null, null,
                    null));
            }
        }

        for (Player player : players) {
            if (player.longestRoad() > 4 && !player.userId().equals(longestRoad)) {
                longestRoad = player.userId();
                ObservableList<Move> moves = activeGameCache.getMoves();
                moves.add(new Move("0", "42", activeGameCache.getGameId(),
                    tokenProvider.getCurrentUser()._id(), "longest-road", 0, null, null, null,
                    null));
            }
        }
    }

    /**
     * @param b updates the trade ratios if the passed Building is placed on a Harbor
     */
    public void updateBestTradeRatio(Building b) {
        HexCorner c = b.toIdentifiableHexCorner();
        activeGameCache.getHarbors().stream().filter(h -> h.getCorners().stream().anyMatch(
            hc -> hc.equals(c))).findAny().ifPresent(this::updateTradeRatio);
    }

    /**
     * @param h updates the best trade ratio for the passed Harbor
     */
    private void updateTradeRatio(Harbor h) {
        if (h.type() == null) {
            activeGameCache.getTradeRatios().forEach(
                (key, value) -> activeGameCache.getTradeRatios().put(key, value < 3 ? value : 3));
        } else {
            activeGameCache.getTradeRatios().put(h.type(), 2);
        }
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
                case "drop" -> {
                    log.info("AGS", "Dropping expected, dropping resources...");
                    handleNextEvent("drop");
                    activeGameCache.getMoves().add(
                        new Move("0", "0", activeGameCache.getGameId(),
                            tokenProvider.getCurrentUser()._id(), "dropping", 0, null,
                            null, null,
                            null));
                }
                case "rob" -> {
                    log.info("AGS", "Robbing expected, robbing...");
                    handleNextEvent("rob");
                }
                case "offer" -> {
                    log.info("AGS", "Trade offer expected, handling...");
                    if (activeGameCache.getCurrentMove().get().userId()
                        .equals(activeGameCache.getTradeOriginUserId().get())) {
                        handleNextEvent("offer");
                    }
                }
                case "accept" -> {
                    log.info("AGS", "Trade acceptance expected, handling...");
                    handleNextEvent("accept");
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

    // ---------------------------------------------------------------------
    //  Shared helper – canonical road endpoint computation (canonical side 0/6)
    // ---------------------------------------------------------------------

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
            Building optimistic = new Building(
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

        this.pioneersService.build(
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
     * Returns a descriptive label of the current game state in the form of a map with keys "name"
     * (current player’s name) and "action" (expected move).  If the data required to build the
     * label is not yet available an empty map is returned.  Whenever a non-empty label is produced
     * it is also stored in the ActiveGameCache so listeners can access it reactively.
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

        java.util.Map<String, String> label = java.util.Map.of(
            "name", user.name(),
            "action", currentGameState.expectedMoves().getFirst().action()
        );

        EventUtil eventUtil = new EventUtil(
            "change-label",
            "gameId", activeGameCache.getGameId(),
            "state", label
        );
        this.eventDispatcher.emit(eventUtil.getEvent());
        activeGameCache.setGameStateLabelMap(label);
        return label;
    }

    // ---------------------------------------------------------------------
    //  Side-agnostic helpers used exclusively by validateRoadPlacement
    // ---------------------------------------------------------------------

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

        Set<String> candidate = endpointCoordSet(x, z, side);
        if (candidate.isEmpty()) {
            return false;
        }

        String myPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        Set<String> myRoadCoords = new HashSet<>();
        Set<String> mySettlementEdgeCoords = new HashSet<>();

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

                for (HexGridUtil.RoadKey rk :
                    HexGridUtil.enumerateRoadsAtVertex(vx, vz,
                        vSide)) {
                    mySettlementEdgeCoords.addAll(endpointCoordSet(rk.x(), rk.z(), rk.side()));
                }
            }
        }

        // Placement rule
        return !Collections.disjoint(candidate, myRoadCoords)
            || !Collections.disjoint(candidate, mySettlementEdgeCoords);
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

        List<NeighborCheck> conflictingPositions = switch (side) {
            case 0 -> List.of(
                new NeighborCheck(x + 1, z - 2, 6),
                new NeighborCheck(x + 1, z - 1, 6),
                new NeighborCheck(x, z - 1, 6)
            );
            case 6 -> List.of(
                new NeighborCheck(x, z + 1, 0),
                new NeighborCheck(x - 1, z + 1, 0),
                new NeighborCheck(x - 1, z, 0)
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

        List<HexGridUtil.VertexKey> neighbours =
            HexGridUtil.enumerateNeighbourVertices(vx, vz, vSide);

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

            for (HexGridUtil.VertexKey nv : neighbours) {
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
            for (HexGridUtil.RoadKey rk : incident) {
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
     * Sends a move to the server to roll the dice during the founding phase.
     */
    public void rollDiceForFounding() {
        subscriber.subscribe(
            this.pioneersService.move(
                this.activeGameCache.getGameId(),
                "founding-roll",
                null,
                null,
                null,
                null
            ).subscribe(
                move -> log.info("AGS", "Founding roll successful: {}", move),
                throwable -> log.error("AGS", "Error during founding roll: {}", throwable)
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
                null,
                null,
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Dice rolled successfully: {}", move);
                    ActiveGameCache.rounds++;
                },
                throwable -> log.error("AGS", "Error rolling dice: {}", throwable)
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
                null,
                null,
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Turn finished successfully: {}", move),
                throwable -> log.error("AGS", "Error finishing turn: {}", throwable)
            )
        );
    }

    /**
     * Sends a move to the server to make an offer to all Players.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void startTrade(
        Map<Resources, Integer> resources,
        Runnable onSuccess,
        Runnable onFailure
    ) {
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "build",
                resources,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Global offer made successfully as Origin: {}", move);
                    // Initialize trade status for all players to 0 (not yet reacted)
                    for (Player p : activeGameCache.getPlayers()) {
                        activeGameCache.getTradeStatus().put(p, 0);
                        log.debug("AGS", "Set Trade Status 0 for player: {}", p);
                    }
                    // Capture initial reacting players and snapshot of offer
                    activeGameCache.getExpectedMoves().stream()
                        .filter(em -> "offer".equals(em.action()))
                        .findFirst()
                        .ifPresent(em -> {
                            // snapshot player IDs
                            reactingPlayerIdsSnapshot.clear();
                            reactingPlayerIdsSnapshot.addAll(em.players());
                            // snapshot resources
                            initialTradeOfferSnapshot.clear();
                            initialTradeOfferSnapshot.putAll(resources);
                        });
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                },
                throwable -> {
                    log.error("AGS", "Error making offer: {}", throwable);
                    if (onFailure != null) {
                        onFailure.run();
                    }
                }
            )
        );
    }

    /**
     * Handles a single player's reaction by comparing their previousTradeOffer against the initial
     * snapshot and updates the tradeStatus map.
     */
    private void handleTradeReaction(String userId) {
        // find the player object by userId
        Player player = activeGameCache.getPlayers().stream()
            .filter(p -> userId.equals(p.userId()))
            .findFirst().orElse(null);
        if (player == null) {
            return;
        }
        // determine status based on previousTradeOffer
        Map<Resources, Integer> prevOffer = player.previousTradeOffer();
        int status;
        if (prevOffer == null) {
            status = 1; // declined
            log.debug("AGS", "Set Trade Status 1 for player: {}", player);
        } else if (prevOffer.equals(initialTradeOfferSnapshot)) {
            status = 2; // accepted
            log.debug("AGS", "Set Trade Status 2 for player: {}", player);
        } else {
            status = 3; // counter-offer
            log.debug("AGS", "Set Trade Status 3 for player: {}", player);
        }
        activeGameCache.getTradeStatus().put(player, status);
    }

    /**
     * Sends a move to the server to make an offer to the bank with the fixed partner ID
     * `684072366f72202b72406465`.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void bankTrade(
        Map<Resources, Integer> resources,
        Runnable onSuccess,
        Runnable onFailure
    ) {
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "build",
                resources,
                "684072366f72202b72406465"
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Bank trade made successfully: {}", move);
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                },
                throwable -> {
                    log.error("AGS", "Error making bank trade: {}", throwable);
                    if (onFailure != null) {
                        onFailure.run();
                    }
                }
            )
        );
    }

    /**
     * A bank trade is valid if one resource is selected according to its trade ratio. Incoming
     * resources are positive, outgoing resources negative integers. Only one incoming resource is
     * allowed, and 2, 3 or 4 outgoing.
     */
    public boolean evaluateBankTradeValid(Map<Resources, Integer> resources) {
        Resources negativeResource = null;
        for (Map.Entry<Resources, Integer> entry : resources.entrySet()) {
            int value = entry.getValue();
            if (value < 0) {
                if (negativeResource != null) {
                    return false; // More than one negative resource
                }
                negativeResource = entry.getKey();
            }
        }

        if (negativeResource == null) {
            return false; // No negative resource at all
        }

        int ratio = activeGameCache.getTradeRatios().getOrDefault(negativeResource, 4);

        if (Math.abs(resources.get(negativeResource)) != ratio) {
            return false; // Does not match trade ratio
        }

        int positives = 0;
        for (Map.Entry<Resources, Integer> entry : resources.entrySet()) {
            if (entry.getValue() > 0) {
                if (entry.getValue() != 1) {
                    return false; // Incoming amount must be exactly 1
                }
                positives++;
            }
        }

        return positives == 1;
    }

    /**
     * Determines a valid player trade depending on whether the offer is semantically valid. An
     * offer is *invalid* (button disabled) when it is empty, purely negative (gift) or purely
     * positive (begging for a gift).  Mixed positive/negative offers unlock the button.
     */
    public boolean evaluatePlayerTradeValid(Map<Resources, Integer> map) {
        boolean empty = map.values().stream().allMatch(v -> v == 0);
        boolean allNeg = map.values().stream().allMatch(v -> v <= 0) && map.values().stream()
            .anyMatch(v -> v < 0);
        boolean allPos = map.values().stream().allMatch(v -> v >= 0) && map.values().stream()
            .anyMatch(v -> v > 0);
        return !(empty || allNeg || allPos);
    }


    /**
     * Sends a move to the server to counter trade from the origin player with the specified partner
     * and resources.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void counterTradeFromOrigin(
        Map<Resources, Integer> resources
    ) {
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "offer",
                resources,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Trade send successfully: {}", move),
                throwable -> log.error("AGS", "Error accepting trade: {}", throwable)
            )
        );
    }


    /**
     * Declines a trade offer as the trade partner.
     */
    public void declineTradeAsPartner() {
        log.info("AGS", "Declining trade offer as Trade Partner");
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "offer",
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Trade declined successfully as Trade Partner: {}", move),
                throwable -> log.error("AGS", "Error declining trade as Trade Partner: {}",
                    throwable)
            )
        );
    }

    /**
     * Cancels a trade offer as the origin player.
     */
    public void cancelTradeAsOrigin() {
        log.info("AGS", "Canceling trade offer as Origin");
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "accept",
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Trade canceled successfully as Origin: {}", move),
                throwable -> log.error("AGS", "Error canceling trade as Origin: {}", throwable)
            )
        );
    }

    /**
     * Accepts an offer from a partner player.
     *
     * @param partner The ID of the partner player whose offer is being accepted. the amounts.
     */
    public void acceptOfferAsOrigin(
        Player partner
    ) {
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "accept",
                null,
                partner.userId()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Offer accepted successfully as Origin: {}", move),
                throwable -> log.error("AGS", "Error accepting offer: {}", throwable)
            )
        );
    }

    /**
     * Accepts the current trade offer as a trade partner, inverting the resources offered. This
     * method is used when the player is the trade partner and wants to accept the offer.
     */
    public void acceptOfferAsTradePartner() {
        subscriber.subscribe(
            this.pioneersService.trade(
                this.activeGameCache.getGameId(),
                "offer",
                Resources.invert(activeGameCache.getCurrentTradeOffer()), //invert the offer
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Offer accepted successfully as Tradepartner: {}", move),
                throwable -> log.error("AGS", "Error accepting offer: {}", throwable)
            )
        );
    }

    /**
     * Sends a move to the server to drop resources.
     *
     * @param resources A map of resources being dropped, where keys are Resources and values are
     *                  the amounts (non inverted).
     */
    public void dropResources(
        Map<Resources, Integer> resources
    ) {
        subscriber.subscribe(
            this.pioneersService.drop(
                this.activeGameCache.getGameId(),
                "drop",
                Resources.invert(resources) // invert the values to indicate dropping
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Resources dropped successfully: {}", move),
                throwable -> log.error("AGS", "Error dropping resources: {}", throwable)
            )
        );
    }

    /**
     * Sends a move to the server to rob a player at the specified coordinates.
     *
     * @param targetPlayerId The ID of the player being robbed.
     * @param x              The cube X coordinate of the tile being robbed.
     * @param y              The cube Y coordinate of the tile being robbed.
     * @param z              The cube Z coordinate of the tile being robbed.
     */
    public void robPlayer(
        String targetPlayerId,
        int x,
        int y,
        int z
    ) {
        subscriber.subscribe(
            this.pioneersService.rob(
                this.activeGameCache.getGameId(),
                new RobDto(x, y, z, targetPlayerId)
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS", "Robbed player successfully: {}", move);
                    ActiveGameCache.robbersMoved++;
                },
                throwable -> log.error("AGS",
                    "Error robbing player: {}" + " x:" + x + " y:" + y + " z:" + z + " target: "
                        + targetPlayerId + " calling player: "
                        + activeGameCache.getCurrentPlayerProperty().get().userId(),
                    throwable.getMessage())
            )
        );
    }

    /**
     * this method is for cleanup and disposal of this object
     */
    public void clean() {
        // TODO: do cleanup / this method is called by the burger menu while leaving a active match
        activeGameCache.getBuildings().removeListener(ownBuildingAddedListener);
        activeGameCache.getPlayers().removeListener(playerAddedListener);
        this.subscriber.dispose();
    }

    private record NeighborCheck(int q, int r, int side) {

    }
}
