package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.HexCorner;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.EventDispatcher;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import javafx.embed.swing.JFXPanel;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ActiveGameServiceExtraTest {

    @BeforeAll
    public static void initJavaFX() {
        // initialize JavaFX toolkit for FX_SCHEDULER
        new JFXPanel();
    }

    private ActiveGameService service;
    private ActiveGameCache cache;
    private PioneersService pioneers;
    private Subscriber subscriber;
    private EventDispatcher dispatcher;
    private GameActionManager gameActionManager;
    private TradingManager tradingManager;

    @BeforeEach
    void setUp() {
        service = new ActiveGameService();
        cache = mock(ActiveGameCache.class);
        pioneers = mock(PioneersService.class);
        subscriber = mock(Subscriber.class);
        dispatcher = mock(EventDispatcher.class);
        gameActionManager = mock(GameActionManager.class);
        tradingManager = mock(TradingManager.class);

        service.activeGameCache = cache;
        service.pioneersService = pioneers;
        service.subscriber = subscriber;
        service.eventDispatcher = dispatcher;
        service.gameActionManager = gameActionManager;
        service.tradingManager = tradingManager;
        tradingManager.activeGameCache = cache;

        // stub cache basics
        when(cache.getGameId()).thenReturn("gameId");
        // ensure there's always a mutable trade–ratio map underneath
        ObservableMap<Resources, Integer> tradeRatios =
            FXCollections.observableMap(new HashMap<>());
        when(cache.getTradeRatios()).thenReturn(tradeRatios);
    }

    /**
     * Computes road endpoints for valid sides and returns empty for invalid sides.
     */
    @Test
    void testGetRoadEndpointKeys_validAndInvalidSides() {
        // side=3 should yield exactly two endpoints
        Set<String> ep3 = ActiveGameService.getRoadEndpointKeys(0, 0, 3);
        assertEquals(2, ep3.size());
        assertTrue(ep3.contains("1,0,-1|6"));
        assertTrue(ep3.contains("0,-1,1|0"));

        // an odd side (e.g. 1) is invalid
        assertTrue(ActiveGameService.getRoadEndpointKeys(0, 0, 1).isEmpty());
    }

    /**
     * Strips the side suffix from road endpoint keys to yield the coordinate set.
     */
    @Test
    void testEndpointCoordSet_stripsSuffix() {
        Set<String> coords = ActiveGameService.endpointCoordSet(0, 0, 3);
        assertEquals(Set.of("1,0,-1", "0,-1,1"), coords);
    }

    /**
     * Calculates longest road length for empty and single-road scenarios.
     */
    @Test
    void testCalculateLongestRoad_emptyAndSingle() {
        // no roads → zero
        when(gameActionManager.calculateLongestRoad(anyString())).thenReturn(0);
        assertEquals(0, service.calculateLongestRoad("player1"));

        // one road → length 1
        when(gameActionManager.calculateLongestRoad(anyString())).thenReturn(1);
        assertEquals(1, service.calculateLongestRoad("player1"));
    }

    /**
     * Validates bank trade logic against various resource offer configurations.
     */
    @Test
    void testEvaluateBankTradeValid_variousCases() {
        Map<Resources, Integer> offer = new HashMap<>();

        when(tradingManager.evaluateBankTradeValid(any())).thenCallRealMethod();

        // no negative resource at all → invalid
        assertFalse(service.evaluateBankTradeValid(offer));

        // two negatives → invalid
        offer.put(Resources.BRICK, -1);
        offer.put(Resources.WOOL, -3);
        assertFalse(service.evaluateBankTradeValid(offer));

        // reset, wrong ratio (default=4) → invalid
        offer.clear();
        offer.put(Resources.BRICK, -2);
        offer.put(Resources.ORE, 1);
        assertFalse(service.evaluateBankTradeValid(offer));

        // set custom ratio=3 for BRICK
        cache.getTradeRatios().put(Resources.BRICK, 3);

        // two positives → invalid
        offer.clear();
        offer.put(Resources.BRICK, -3);
        offer.put(Resources.GRAIN, 2);
        assertFalse(service.evaluateBankTradeValid(offer));

        // finally one negative of correct size and one positive=1 → valid
        offer.clear();
        offer.put(Resources.BRICK, -3);
        offer.put(Resources.GRAIN, 1);
        assertTrue(service.evaluateBankTradeValid(offer));

        // correct default ratio (4:1) → valid
        offer.clear();
        offer.put(Resources.ORE, -4);
        offer.put(Resources.WOOL, 1);
        assertTrue(service.evaluateBankTradeValid(offer));
    }

    /**
     * Checks if player trade validation is correctly delegated.
     */
    @Test
    void testEvaluatePlayerTradeValid_delegates() {
        Map<Resources, Integer> offer = Map.of(Resources.GRAIN, 1, Resources.WOOL, -1);
        when(tradingManager.evaluatePlayerTradeValid(offer)).thenReturn(true);
        assertTrue(service.evaluatePlayerTradeValid(offer));
        verify(tradingManager).evaluatePlayerTradeValid(offer);
    }

    /**
     * Verifies that starting a trade is delegated to the TradingManager.
     */
    @Test
    void testStartTrade_delegates() {
        Map<Resources, Integer> offer = Map.of(Resources.GRAIN, 1, Resources.WOOL, -1);
        Runnable onSuccess = () -> {
        };
        Runnable onFailure = () -> {
        };

        service.startTrade(offer, onSuccess, onFailure);
        verify(tradingManager).startTrade(offer, onSuccess, onFailure);
    }

    /**
     * Tests that bank trading invokes the service and subscriber correctly.
     */
    @Test
    void testBankTrade_invokesServiceAndSubscriber() {
        Map<Resources, Integer> offer = Map.of(Resources.GRAIN, -4, Resources.WOOL, 1);
        Runnable onSuccess = () -> {
        };
        Runnable onFailure = () -> {
        };

        service.bankTrade(offer, onSuccess, onFailure);
        verify(tradingManager).bankTrade(offer, onSuccess, onFailure);
    }
}