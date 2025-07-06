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
import javafx.collections.ObservableList;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import javafx.embed.swing.JFXPanel;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

    @BeforeEach
    void setUp() {
        service = new ActiveGameService();
        cache = mock(ActiveGameCache.class);
        pioneers = mock(PioneersService.class);
        subscriber = mock(Subscriber.class);
        dispatcher = mock(EventDispatcher.class);

        service.activeGameCache = cache;
        service.pioneersService = pioneers;
        service.subscriber = subscriber;
        service.eventDispatcher = dispatcher;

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
        when(cache.getBuildings()).thenReturn(FXCollections.observableArrayList());
        assertEquals(0, service.calculateLongestRoad("player1"));

        // one road → length 1
        Building single = new Building(0, 0, 0, "r1", 3, BuildingEnum.ROAD, "game", "player1");
        when(cache.getBuildings())
            .thenReturn(FXCollections.observableArrayList(single));
        assertEquals(1, service.calculateLongestRoad("player1"));
    }

    /**
     * Validates bank trade logic against various resource offer configurations.
     */
    @Test
    void testEvaluateBankTradeValid_variousCases() {
        Map<Resources, Integer> offer = new HashMap<>();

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

        // set custom ratio=3 but two positives → invalid
        cache.getTradeRatios().put(Resources.BRICK, 3);
        offer.clear();
        offer.put(Resources.BRICK, -3);
        offer.put(Resources.GRAIN, 2);
        assertFalse(service.evaluateBankTradeValid(offer));

        // finally one negative of correct size and one positive=1 → valid
        offer.clear();
        offer.put(Resources.BRICK, -3);
        offer.put(Resources.GRAIN, 1);
        assertTrue(service.evaluateBankTradeValid(offer));
    }

    /**
     * Updates trade ratios based on harbor presence and type.
     */
    @Test
    void testUpdateBestTradeRatio_nullAndTypedHarbor() {
        // prepare a building at corner
        HexCorner hc = mock(HexCorner.class);
        Building b = mock(Building.class);
        when(b.toIdentifiableHexCorner()).thenReturn(hc);

        Harbor harbor = mock(Harbor.class);
        when(harbor.getCorners()).thenReturn(List.of(hc));
        // initial map: wool=5
        Map<Resources, Integer> ratios = cache.getTradeRatios();
        ratios.put(Resources.WOOL, 5);

        // 1) harbor.type()==null → clip every value ≤3
        when(harbor.type()).thenReturn(null);
        when(cache.getHarbors()).thenReturn(FXCollections.observableArrayList(harbor));
        service.updateBestTradeRatio(b);
        assertEquals(3, ratios.get(Resources.WOOL));

        // 2) harbor.type()==ORE → set that key to 2
        ratios.clear();
        when(harbor.type()).thenReturn(Resources.ORE);
        service.updateBestTradeRatio(b);
        assertEquals(2, ratios.get(Resources.ORE));
    }

    /**
     * Verifies registering and unregistering listeners via the dispatcher.
     */
    @Test
    void testAddAndRemoveDispatcher() {
        Object listener = new Object();
        service.addDispatcher(listener);
        verify(dispatcher).register(listener);

        service.removeDispatcher(listener);
        verify(dispatcher).unregister(listener);
    }

    /**
     * Initiates a bank trade and ensures the subscriber is invoked.
     */
    @Test
    void testBankTrade_invokesServiceAndSubscriber() {
        Map<Resources, Integer> offer = Map.of(Resources.GRAIN, -4, Resources.ORE, 1);
        // stub the REST call to return an Observable that immediately completes
        when(pioneers.trade("gameId", "build", offer, "684072366f72202b72406465"))
            .thenReturn(Observable.empty());

        service.bankTrade(offer, null, null);

        verify(pioneers)
            .trade("gameId", "build", offer, "684072366f72202b72406465");
        verify(subscriber).subscribe(any(Disposable.class));
    }
}