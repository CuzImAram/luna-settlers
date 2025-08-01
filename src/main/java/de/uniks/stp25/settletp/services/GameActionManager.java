package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.HexCorner;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.cache.GameStatisticsCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.dto.RobDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

/**
 * Handles building creation, robbing, resource dropping, and victory point tracking
 */
@Singleton
public class GameActionManager {

    private static final AppLogger log = AppLogger.of(GameActionManager.class);

    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    GameStatisticsCache statisticsCache;
    @Inject
    Subscriber subscriber;

    // Listeners for tracking game state changes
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
        checkBiggestAlienInvasion();
    };

    // Snapshots for tracking changes
    private final Map<String, Integer> victoryPointsSnapshot = new HashMap<>();
    private String longestRoad = null;
    private String biggestAlienInvasion = null;

    @Inject
    public GameActionManager() {
    }

    /**
     * Initialize listeners for building and player changes
     */
    public void initializeListeners() {
        activeGameCache.getBuildings().addListener(ownBuildingAddedListener);
        activeGameCache.getPlayers().addListener(playerAddedListener);
    }

    /**
     * Sends a move to the server to create a building.
     *
     * @param action   The action type for the move.
     * @param building The DTO containing building information.
     */
    public void createBuilding(String action, CreateBuildingDto building) {
        log.info("GAM", "Creating building with action: {}, building: {}", action, building);
        // Optimistic UI update: add a temporary building to the cache so the board updates
        // immediately. This is especially noticeable for roads that would otherwise only appear
        // once the server pushes the WebSocket update (which can be delayed until another move is
        // performed). We create a minimal Building record with a locally generated ID so it can
        // be replaced seamlessly by the authoritative update later.

        final Building[] optimisticHolder = new Building[1];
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
            optimisticHolder[0] = optimistic;
            activeGameCache.getBuildings().add(optimistic);
            // The subsequent WebSocket "created" event will arrive with the official ID and will
            // therefore replace this optimistic entry automatically via the cache's listener.
        } catch (Exception ex) {
            // Optimistic update failed – continue without it (UI will update on WS event)
            log.warn("GAM", "Unable to apply optimistic building update: {}", ex.getMessage());
        }

        subscriber.subscribe(
            pioneersService.build(
                    activeGameCache.getGameId(),
                    action,
                    building
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    move -> {
                        log.info("GAM", "Building created successfully");
                        if (optimisticHolder[0] != null) {
                            Building tmp = optimisticHolder[0];
                            Building replaced = new Building(
                                tmp.x(), tmp.y(), tmp.z(),
                                move.building(),
                                tmp.side(), tmp.type(), tmp.gameId(), tmp.owner()
                            );
                            int idx = activeGameCache.getBuildings().indexOf(tmp);
                            if (idx >= 0) {
                                activeGameCache.getBuildings().set(idx, replaced);
                                optimisticHolder[0] = replaced;
                            }
                        }
                    },
                    throwable -> {
                        log.error("GAM", "Error creating building: {}", throwable);
                        if (optimisticHolder[0] != null) {
                            activeGameCache.getBuildings().remove(optimisticHolder[0]);
                        }
                        Dialog.error(throwable, "Error creating building: " + building);
                    }
                )
        );
    }

    /**
     * Sends a move to the server to drop resources.
     *
     * @param resources A map of resources being dropped, where keys are Resources and values are
     *                  the amounts (non-inverted).
     */
    public void dropResources(
        Map<Resources, Integer> resources
    ) {
        subscriber.subscribe(
            pioneersService.drop(
                activeGameCache.getGameId(),
                "drop",
                Resources.invert(resources) // invert the values to indicate dropping
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("GAM", "Resources dropped successfully: {}", move),
                throwable -> log.error("GAM", "Error dropping resources: {}", throwable)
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
            pioneersService.rob(
                activeGameCache.getGameId(),
                new RobDto(x, y, z, targetPlayerId)
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("GAM", "Robbed player successfully: {}", move);
                    statisticsCache.incrementRobbersMoved();
                },
                throwable -> log.error("GAM",
                    "Error robbing player: {}" + " x:" + x + " y:" + y + " z:" + z + " target: "
                        + targetPlayerId + " calling player: "
                        + activeGameCache.getCurrentPlayerProperty().get().userId(),
                    throwable.getMessage())
            )
        );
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

    /**
     * Sends a message to the eventlog, if a player gains or loses a victorypoint
     */
    void checkNewVictoryPoint() {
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
                    ObservableList<de.uniks.stp25.settletp.model.Move> moves = activeGameCache.getMoves();
                    moves.add(new de.uniks.stp25.settletp.model.Move((difference + ""), "42",
                        activeGameCache.getGameId(),
                        player.userId(), "victory-point", 0, null, null, null, null, null));
                }
            }
        }
    }

    /**
     * Sends a message to the eventlog, if a player gains or loses the longest road
     */
    void checkNewLongestRoad() {
        if (activeGameCache.getState().get() == null) {
            return;
        }
        String longestRoadHolder = activeGameCache.getState().get().longestRoadHolder();
        longestRoadHolder = longestRoadHolder == null ? "" : longestRoadHolder;
        ObservableList<Player> players = activeGameCache.getPlayers();
        for (Player player : players) {
            if (player.userId().equals(longestRoad) && !longestRoadHolder.equals(player.userId())) {
                longestRoad = null;
                ObservableList<de.uniks.stp25.settletp.model.Move> moves = activeGameCache.getMoves();
                moves.add(
                    new de.uniks.stp25.settletp.model.Move("0", "42", activeGameCache.getGameId(),
                        player.userId(), "longest-road", 0, null, null, null, null, null));
            }
        }

        for (Player player : players) {
            if (longestRoadHolder.equals(player.userId())
                && !player.userId().equals(longestRoad)) {
                longestRoad = player.userId();
                ObservableList<de.uniks.stp25.settletp.model.Move> moves = activeGameCache.getMoves();
                moves.add(
                    new de.uniks.stp25.settletp.model.Move("1", "42", activeGameCache.getGameId(),
                        player.userId(), "longest-road", 0, null, null, null, null, null));
            }
        }
    }

    void checkBiggestAlienInvasion() {
        ObservableList<Player> players = activeGameCache.getPlayers();
        for (Player player : players) {
            if (player.hasLargestArmy() && !player.userId().equals(biggestAlienInvasion)) {
                ObservableList<de.uniks.stp25.settletp.model.Move> moves = activeGameCache.getMoves();
                if (biggestAlienInvasion == null) {
                    moves.add(
                        new de.uniks.stp25.settletp.model.Move("0", "42",
                            activeGameCache.getGameId(),
                            player.userId(), "biggest-alien-invasion", 0, null, null, null, null,
                            null));
                } else {
                    moves.add(
                        new de.uniks.stp25.settletp.model.Move("1", "42",
                            activeGameCache.getGameId(),
                            player.userId(), "biggest-alien-invasion", 0, null, null, null, null,
                            null));
                }
                biggestAlienInvasion = player.userId();
            }
        }
    }

    /**
     * calculate, how many connecting roads a player has. becomes unnecessary after server patch
     * 3.5.1. I have not deleted this function, in case it is needed later (The sever has proven to
     * be untrustworthy, when it comes to calculating the longest road)
     */
    public int calculateLongestRoad(String userId) {
        HashSet<Set<String>> roads = new HashSet<>();
        HashSet<String> allEndpoints = new HashSet<>();

        for (Building building : activeGameCache.getBuildings()) {
            if (building.owner().equals(userId) && building.type().equals(BuildingEnum.ROAD)) {
                Set<String> endPoints = BuildingPlacementValidator.getRoadEndpointKeys(building.x(),
                    building.z(),
                    building.side());
                roads.add(endPoints);
                allEndpoints.addAll(endPoints);
            }
        }

        int longestRoadLength = 0;
        for (String endPoint : allEndpoints) {
            int length = longestRoadFromNode(endPoint,  roads, new HashSet<>());
            longestRoadLength = Math.max(length, longestRoadLength);
        }

        return longestRoadLength;
    }

    /**
     * calculate the longest path in a graph starting at a certain node. uses backtracking (dfs)
     */
    private int longestRoadFromNode(String start, HashSet<Set<String>> edges,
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
                int length = longestRoadFromNode(secondNode, edges, visitedEdges) + 1;
                maxLength = Math.max(maxLength, length);
                visitedEdges.remove(edge);
            }
        }
        return maxLength;
    }

    /**
     * Clean up listeners
     */
    public void clean() {
        activeGameCache.getBuildings().removeListener(ownBuildingAddedListener);
        activeGameCache.getPlayers().removeListener(playerAddedListener);
    }
}
