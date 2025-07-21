package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.EventDispatcher;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ActiveGameServiceTest {

    private ActiveGameService ags;

    @BeforeAll
    static void initToolkit() {
        try {
            Platform.startup(() -> {
            }); // only if not already running
        } catch (IllegalStateException e) {
            // Already initialized, ignore
        }
    }

    @BeforeEach
    void setUp() {
        ags = new ActiveGameService();
        ags.activeGameCache = new ActiveGameCache();
        ags.tokenProvider = mock(TokenProvider.class);
        ags.pioneersService = mock(PioneersService.class);
        ags.eventDispatcher = mock(EventDispatcher.class);
        ags.subscriber = mock(Subscriber.class);

        // Default current player for tests that need it
        ags.activeGameCache.getCurrentPlayerProperty().set(
            new Player("game", "me", "", true, 0, Map.of(), Map.of(), 0, 0, false, false, Map.of(),
                null, 0)
        );
        when(ags.tokenProvider.getCurrentUser())
            .thenReturn(new User("me", "", "", "", "", null));
    }

    @Test
    void testGetRoadEndpointKeys_AllBranches() {
        var res = ActiveGameService.getRoadEndpointKeys(0, 0, 3);
        assertTrue(res.stream().anyMatch(s -> s.endsWith("|6")));

        res = ActiveGameService.getRoadEndpointKeys(0, 0, 7);
        assertTrue(res.stream().anyMatch(s -> s.endsWith("|0")));

        res = ActiveGameService.getRoadEndpointKeys(0, 0, 11);
        assertTrue(res.stream().anyMatch(s -> s.endsWith("|0")));

        res = ActiveGameService.getRoadEndpointKeys(0, 0, 1);
        assertTrue(res.isEmpty());
    }

    @Test
    void testCalculateLongestRoad() {
        ags.activeGameCache.getBuildings().add(
            new Building(0, 0, 0, "id", 3, BuildingEnum.ROAD, "game", "me")
        );
        ags.activeGameCache.getBuildings().add(
            new Building(0, 0, 0, "id2", 7, BuildingEnum.ROAD, "game", "me")
        );
        int result = ags.calculateLongestRoad("me");
        assertTrue(result >= 1);
    }

    @Test
    void testValidateRoadPlacement() {
        ags.activeGameCache.getBuildings().add(
            new Building(0, 0, 0, "id", 3, BuildingEnum.ROAD, "game", "me")
        );
        boolean valid = ags.validateRoadPlacement(0, 0, 0, 3, BuildingEnum.ROAD);
        assertTrue(valid);
        boolean invalid = ags.validateRoadPlacement(0, 0, 0, 3, BuildingEnum.CITY);
        assertFalse(invalid);
    }

    @Test
    void testValidateBuildingPlacement() {
        ags.activeGameCache.getBuildings().add(
            new Building(1, 0, -1, "id", 6, BuildingEnum.SETTLEMENT, "game", "me")
        );
        boolean invalid = ags.validateBuildingPlacement(0, 0, 0, 0, BuildingEnum.SETTLEMENT);
        assertFalse(invalid);
        boolean invalid2 = ags.validateBuildingPlacement(0, 0, 0, 0, BuildingEnum.ROAD);
        assertFalse(invalid2);
    }

    @Test
    void testEvaluateBankTradeValid() {
        ags.activeGameCache.getTradeRatios().put(Resources.BRICK, 2);
        var valid = ags.evaluateBankTradeValid(Map.of(Resources.BRICK, -2, Resources.ORE, 1));
        var invalid = ags.evaluateBankTradeValid(Map.of(Resources.BRICK, -3, Resources.ORE, 1));
        var invalid2 = ags.evaluateBankTradeValid(Map.of(Resources.BRICK, -2));
        assertTrue(valid);
        assertFalse(invalid);
        assertFalse(invalid2);
    }

    @Test
    void testEvaluatePlayerTradeValid() {
        assertFalse(ags.evaluatePlayerTradeValid(Map.of(Resources.BRICK, 0)));
        assertFalse(ags.evaluatePlayerTradeValid(Map.of(Resources.BRICK, -1)));
        assertFalse(ags.evaluatePlayerTradeValid(Map.of(Resources.BRICK, 1)));
        assertTrue(ags.evaluatePlayerTradeValid(Map.of(Resources.BRICK, -1, Resources.ORE, 1)));
    }

    @Test
    void testAddAndRemoveDispatcher() {
        Object listener = new Object();
        ags.addDispatcher(listener);
        ags.removeDispatcher(listener);
        verify(ags.eventDispatcher).register(listener);
        verify(ags.eventDispatcher).unregister(listener);
    }

    @Test
    void testGetGameStateLabelEmptyAndNonEmpty() {
        Map<String, String> label = ags.getGameStateLabel();
        assertTrue(label.isEmpty());

        ags.activeGameCache.getState()
            .set(new State("", "", List.of(new ExpectedMove("roll", List.of("me"))), null, "", ""));
        ags.activeGameCache.getUsers().put("me", new User("me", "Hans", "online", "", "", null));
        label = ags.getGameStateLabel();
        assertEquals("Hans", label.get("name"));
    }

    @Test
    void testCreateBuildingOptimistic() {
        var dto = new CreateBuildingDto(0, 0, 0, 0, BuildingEnum.ROAD);
        ags.activeGameCache.setGameId("gameId");
        when(ags.pioneersService.build(any(), any(), any()))
            .thenReturn(
                Observable.just(
                    new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        ags.createBuilding("build", dto);
        assertFalse(ags.activeGameCache.getBuildings().isEmpty());
    }

    @Test
    void testHandleExpectedMoves_AllCases() {
        ags.activeGameCache.getCurrentPlayerProperty().set(
            new Player("game", "me", "", true, 0, Map.of(), Map.of(), 0, 0, false, false, Map.of(), null, 0)
        );

        var moves = List.of(
            "founding-roll",
            "founding-settlement-1",
            "founding-settlement-2",
            "founding-road-1",
            "founding-road-2",
            "roll",
            "build",
            "drop",
            "rob",
            "offer",
            "accept"
        );

        for (String action : moves) {
            ExpectedMove em = new ExpectedMove(action, List.of("me"));
            ags.activeGameCache.getCurrentMove()
                .set(new Move("0", "0", "", "me", "offer", 0, null, null, null, null, null));
            ags.activeGameCache.getTradeOriginUserId().set("me");
            ags.activeGameCache.getMoves().clear();
            ags.handleExpectedMoves(em);
        }
    }

    @Test
    void testStartBankRollFinish() {
        when(ags.pioneersService.getPlayers(any())).thenReturn(Observable.just(List.of()));
        when(ags.pioneersService.trade(any(), any(), any(), any())).thenReturn(
            Observable.just(
                new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        when(ags.pioneersService.move(any(), any(), any(), any(), any(), any(), any())).thenReturn(
            Observable.just(
                new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        ags.startTrade(Map.of(), null, null);
        ags.bankTrade(Map.of(Resources.BRICK, 4), null, null);
        ags.rollDiceForFounding();
        ags.rollDice();
        ags.finishTurn();
    }

    @Test
    void testCounterDeclineCancelAcceptRobDropEtc() {
        when(ags.pioneersService.trade(any(), any(), any(), any())).thenReturn(
            Observable.just(
                new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        when(ags.pioneersService.drop(any(), any(), any())).thenReturn(
            Observable.just(
                new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        when(ags.pioneersService.rob(any(), any())).thenReturn(
            Observable.just(
                new Move(null, null, null, null, null, 0, null, null, null, null, null)));
        ags.counterTradeFromOrigin(Map.of());
        ags.declineTradeAsPartner();
        ags.cancelTradeAsOrigin();
        ags.acceptOfferAsOrigin(
            new Player("game", "partner", "", true, 0, Map.of(), Map.of(), 0, 0,false, false, Map.of(), null,
                0));
        ags.acceptOfferAsTradePartner();
        ags.dropResources(Map.of(Resources.BRICK, 1));
        ags.robPlayer("target", 0, 0, 0);
        ags.clean();
    }
}