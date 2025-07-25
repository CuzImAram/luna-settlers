package de.uniks.stp25.settletp.controller;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.BoardService;
import io.reactivex.rxjava3.core.Observable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.testfx.util.WaitForAsyncUtils;


public class AppTest extends InGameControllerTest {

    @BeforeEach
    public void setUpTestData() {
        var userService = testComponent.userService();
        var createdUser = userService.createUser("newUser", null, "TestPass1234!").blockingFirst();
        assertEquals("newUser", createdUser.name());

        var gameService = testComponent.gamesService();
        var gamesRepo = testComponent.gamesRepository();
        // Mock createGame so that it returns TEST_GAME
        Game TEST_GAME = new Game(
            "0", "0", "game_created", "TEST_GAME", createdUser._id(), 0, false, null);
        Mockito.doReturn(Observable.just(TEST_GAME))
            .when(gamesRepo).createGame(any());

        var createdGame = gameService.createGame("TEST_GAME", null).blockingFirst();
        assertEquals(TEST_GAME._id(), createdGame._id());

        Platform.runLater(() -> inGameController.game = createdGame);
        waitForFxEvents();

        Platform.runLater(() -> {
            inGameController.activeGameCache.getPlayers().setAll(
                List.of(TestConstants.PLAYER, TestConstants.PLAYER_2));

            State state = new State(
                "0", createdGame._id(),
                List.of(new ExpectedMove("founding-roll", List.of(OWN_USER._id()))),
                new Point3D(0, 0, 0), null, null
            );
            inGameController.activeGameCache.getState().set(state);

            var dummyMap = new de.uniks.stp25.settletp.model.Map(
                createdGame._id(),
                List.of(new Tile(0, 0, 0,
                    TileType.DESERT, 0)),
                List.of()
            );

            // Update the map through the board cache instead of directly
            // This will automatically trigger computeBoardTopology()
            if (inGameController.activeGameCache.boardCache != null) {
                inGameController.activeGameCache.boardCache.updateMap(dummyMap);
            } else {
                // Fallback for tests where boardCache might not be properly injected
                inGameController.activeGameCache.getMap().set(dummyMap);
            }
        });
        waitForFxEvents();
    }

    @Test
    public void runCompleteFoundingPhase() throws Exception {
        var agsSpy = Mockito.spy(inGameController.activeGameService);
        inGameController.activeGameService = agsSpy;

        Field roadPreview = BoardService.class.getDeclaredField("roadPreviewActive");
        Field settlementPreview = BoardService.class.getDeclaredField(
            "settlementPreviewActive");
        roadPreview.setAccessible(true);
        settlementPreview.setAccessible(true);

        String[] actions = {
            "founding-roll",
            "founding-settlement-1",
            "founding-road-1",
            "founding-settlement-2",
            "founding-road-2",
            "roll",
            "build"
        };

        for (String action : actions) {
            Platform.runLater(() -> {
                inGameController.activeGameCache.getExpectedMoves().setAll(
                    new ExpectedMove(action, List.of(OWN_USER._id()))
                );

                inGameController.activeGameCache.getState().set(
                    new State(
                        "0",
                        inGameController.game._id(),
                        List.of(new ExpectedMove(action, List.of(OWN_USER._id()))),
                        new Point3D(0, 0, 0), null, null
                    )
                );
            });
            waitForFxEvents();
        }

        WaitForAsyncUtils.sleep(5, TimeUnit.SECONDS);

        assertTrue(inGameController.turnLabel.getText().contains("Building"));

        Mockito.verify(agsSpy, Mockito.atLeastOnce()).rollDice();

        var pioneersServiceSpy = Mockito.spy(testComponent.pioneersService());
        // inject spy back if others hold reference
        inGameController.activeGameService.pioneersService = pioneersServiceSpy;
        Mockito.lenient()
            .when(pioneersServiceSpy.move(any(), any(), any(), any(), any(), any(), any()))
            .thenAnswer(inv -> {
                CreateBuildingDto dto =
                    inv.getArgument(2);
                return Observable.just(new Move(
                    "m" + System.nanoTime(), "0", inGameController.game._id(), OWN_USER._id(),
                    "build", 0, "", null, null, null, null));
            });

        java.util.function.Consumer<Runnable> runFx = run -> {
            Platform.runLater(run);
            waitForFxEvents();
        };

        de.uniks.stp25.settletp.model.dto.CreateBuildingDto roadDto =
            new de.uniks.stp25.settletp.model.dto.CreateBuildingDto(0, 0, 0, 3,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.ROAD);
        runFx.accept(() -> agsSpy.createBuilding("build", roadDto));

        de.uniks.stp25.settletp.model.Building ROAD_BUILDING =
            new de.uniks.stp25.settletp.model.Building(0, 0, 0, "r1", 3,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.ROAD,
                inGameController.game._id(), OWN_USER._id());
        buildingSubject.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
            "games." + inGameController.game._id() + ".buildings." + ROAD_BUILDING._id()
                + ".created",
            ROAD_BUILDING));

        waitForFxEvents();

        de.uniks.stp25.settletp.model.dto.CreateBuildingDto settlementDto =
            new de.uniks.stp25.settletp.model.dto.CreateBuildingDto(0, 0, 0, 0,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.SETTLEMENT);
        runFx.accept(() -> agsSpy.createBuilding("build", settlementDto));

        de.uniks.stp25.settletp.model.Building SETTLEMENT_NEW =
            new de.uniks.stp25.settletp.model.Building(0, 0, 0, "s3", 0,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.SETTLEMENT,
                inGameController.game._id(), OWN_USER._id());
        buildingSubject.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
            "games." + inGameController.game._id() + ".buildings." + SETTLEMENT_NEW._id()
                + ".created",
            SETTLEMENT_NEW));
        waitForFxEvents();

        de.uniks.stp25.settletp.model.dto.CreateBuildingDto cityDto =
            new de.uniks.stp25.settletp.model.dto.CreateBuildingDto(0, 0, 0, 0,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.CITY);
        runFx.accept(() -> agsSpy.createBuilding("build", cityDto));

        de.uniks.stp25.settletp.model.Building CITY_BUILDING =
            new de.uniks.stp25.settletp.model.Building(0, 0, 0, "s3", 0,
                de.uniks.stp25.settletp.model.enums.BuildingEnum.CITY,
                inGameController.game._id(), OWN_USER._id());
        buildingSubject.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
            "games." + inGameController.game._id() + ".buildings." + CITY_BUILDING._id()
                + ".updated",
            CITY_BUILDING));

        waitForFxEvents();

        assertTrue(inGameController.activeGameCache.getBuildings().stream()
            .anyMatch(b -> b.type() == de.uniks.stp25.settletp.model.enums.BuildingEnum.CITY));
        assertTrue(inGameController.activeGameCache.getBuildings().stream()
            .anyMatch(b -> b.type() == de.uniks.stp25.settletp.model.enums.BuildingEnum.ROAD));

        Mockito.verify(agsSpy, Mockito.atLeast(3)).createBuilding(Mockito.eq("build"), any());
    }
}
