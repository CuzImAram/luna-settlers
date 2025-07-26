package de.uniks.stp25.settletp.services;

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
import de.uniks.stp25.settletp.model.cache.GameStatisticsCache;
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
import de.uniks.stp25.settletp.util.HexTopologyUtil;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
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

    private static final AppLogger log = AppLogger.of(ActiveGameService.class);

    // _______ Injected Services _____________
    @Inject
    public PioneersService pioneersService;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    GameStatisticsCache statisticsCache;
    @Inject
    Subscriber subscriber;
    @Inject
    EventDispatcher eventDispatcher;

    // _______ Split Service Components _______
    @Inject
    GameFlowManager gameFlowManager;
    @Inject
    TradingManager tradingManager;
    @Inject
    GameActionManager gameActionManager;
    @Inject
    BuildingPlacementValidator placementValidator;

    // _______ Fields ______________
    boolean gameInFoundingPhase = true;
    List<String> finishedFoundingSteps = new ArrayList<>();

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

        // Initialize all split components
        gameFlowManager.initializeListeners();
        gameActionManager.initializeListeners();

        // Initialize the game state label
        getGameStateLabel();
    }

    // ======== DELEGATION METHODS TO MAINTAIN PUBLIC API ========

    // Game Flow Methods (delegated to GameFlowManager)
    public Map<String, String> getGameStateLabel() {
        return gameFlowManager.getGameStateLabel();
    }

    public void rollDiceForFounding() {
        gameFlowManager.rollDiceForFounding();
    }

    public void rollDice() {
        gameFlowManager.rollDice();
    }

    public void finishTurn() {
        gameFlowManager.finishTurn();
    }

    // Building and Action Methods (delegated to GameActionManager)
    public void createBuilding(String action, CreateBuildingDto building) {
        gameActionManager.createBuilding(action, building);
    }

    public void dropResources(Map<Resources, Integer> resources) {
        gameActionManager.dropResources(resources);
    }

    public void robPlayer(String targetPlayerId, int x, int y, int z) {
        gameActionManager.robPlayer(targetPlayerId, x, y, z);
    }

    public void updateBestTradeRatio(Building b) {
        gameActionManager.updateBestTradeRatio(b);
    }

    public int calculateLongestRoad(String userId) {
        return gameActionManager.calculateLongestRoad(userId);
    }

    // Trading Methods (delegated to TradingManager)
    public void startTrade(Map<Resources, Integer> resources, Runnable onSuccess, Runnable onFailure) {
        tradingManager.startTrade(resources, onSuccess, onFailure);
    }

    public void bankTrade(Map<Resources, Integer> resources, Runnable onSuccess, Runnable onFailure) {
        tradingManager.bankTrade(resources, onSuccess, onFailure);
    }

    public boolean evaluateBankTradeValid(Map<Resources, Integer> resources) {
        return tradingManager.evaluateBankTradeValid(resources);
    }

    public boolean evaluatePlayerTradeValid(Map<Resources, Integer> map) {
        return tradingManager.evaluatePlayerTradeValid(map);
    }

    public void counterTradeFromOrigin(Map<Resources, Integer> resources) {
        tradingManager.counterTradeFromOrigin(resources);
    }

    public void declineTradeAsPartner() {
        tradingManager.declineTradeAsPartner();
    }

    public void cancelTradeAsOrigin() {
        tradingManager.cancelTradeAsOrigin();
    }

    public void acceptOfferAsOrigin(Player partner) {
        tradingManager.acceptOfferAsOrigin(partner);
    }

    public void acceptOfferAsTradePartner() {
        tradingManager.acceptOfferAsTradePartner();
    }

    // Building Placement Validation Methods (delegated to BuildingPlacementValidator)
    public boolean validateRoadPlacement(int x, int y, int z, int side, BuildingEnum buildingType) {
        return placementValidator.validateRoadPlacement(x, y, z, side, buildingType);
    }

    public boolean validateBuildingPlacement(int x, int y, int z, int side, BuildingEnum buildingType) {
        return placementValidator.validateBuildingPlacement(x, y, z, side, buildingType);
    }

    public boolean validateSettlementPlacement(int x, int y, int z, int side, boolean foundingPhase) {
        return placementValidator.validateSettlementPlacement(x, y, z, side, foundingPhase);
    }

    // Static utility methods (kept for backward compatibility)
    public static Set<String> getRoadEndpointKeys(int x, int z, int side) {
        return BuildingPlacementValidator.getRoadEndpointKeys(x, z, side);
    }

    static Set<String> endpointCoordSet(int x, int z, int side) {
        return BuildingPlacementValidator.endpointCoordSet(x, z, side);
    }

    // Event dispatcher methods
    public void addDispatcher(Object listener) {
        eventDispatcher.register(listener);
    }

    public void removeDispatcher(Object listener) {
        eventDispatcher.unregister(listener);
    }

    /**
     * this method is for cleanup and disposal of this object
     */
    public void clean() {
        gameActionManager.clean();
        this.subscriber.dispose();
    }
}
