package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_1;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_2;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_3;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_4;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_5;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_6;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.network.Event;
import java.util.List;
import org.junit.jupiter.api.Test;

public class BoardRendererComponentTest extends InGameControllerTest {


    @Test
    public void updateBuildingsTest() {
        // get initial building count
        int size = inGameController.activeGameCache.getBuildings().size();
        // fire ws events to add new buildings
        List<Event<Building>> events = List.of(
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_1.gameId() + ".created", SETTLEMENT_1),
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_2.gameId() + ".created", SETTLEMENT_2),
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_3.gameId() + ".created", SETTLEMENT_3),
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_4.gameId() + ".created", SETTLEMENT_4),
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_5.gameId() + ".created", SETTLEMENT_5),
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_6.gameId() + ".created", SETTLEMENT_6),
            new Event<>("games." + GAME_2._id() + ".buildings." + STREET.gameId() + ".created", STREET)
        );
        events.forEach(e -> {
            buildingSubject.onNext(e);
        });
        waitForFxEvents();
        // check that buildings are in cache list
        assertEquals(size + events.size(), inGameController.activeGameCache.getBuildings().size());
    }
}
