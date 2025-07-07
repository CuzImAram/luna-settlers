package de.uniks.stp25.settletp.services;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_3;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET1;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET2;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET3;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET4;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ActiveGameServiceTest {

    private ActiveGameService ags;
    private ActiveGameCache agc;

    ObjectProperty<Player> ownPlayerProperty = new SimpleObjectProperty<>(PLAYER);

    @BeforeEach
    void setup() {
        ags = new ActiveGameService();
        agc = mock(ActiveGameCache.class);
        agc.setGameIDandInit(GAME_2._id());
        ags.activeGameCache = agc;
        ags.pioneersService = mock(PioneersService.class);
        ags.tokenProvider = mock(TokenProvider.class);
        when(ags.tokenProvider.getCurrentUser()).thenReturn(OWN_USER);
        when(agc.getCurrentPlayerProperty()).thenReturn(ownPlayerProperty);
    }

    @Test
    void testCreateBuilding() {
        final CreateBuildingDto cb = new CreateBuildingDto(0, 0, 0, 0, BuildingEnum.SETTLEMENT);
        when(ags.pioneersService.build(any(), any(), any())).thenReturn(Observable.just(new Move("1", "0", GAME_2._id(), OWN_USER._id(), "", 0, "", null, null, null)));

        ags.createBuilding("", cb);
        // check that building creation is forwarded to server
        verify(ags.pioneersService).build(any(), any(), eq(cb));
    }


    @Test
    void testValidateRoadPlacement_withInvalidBuildingType() {
        boolean result = ags.validateRoadPlacement(0, 0, 0, 0, BuildingEnum.SETTLEMENT);
        assertFalse(result, "Should return false for non-road building types.");
    }

    @Test
    void testValidateRoadPlacement_withEmptyCandidateSet() {
        ActiveGameService spyService = spy(ags);

        boolean result = spyService.validateRoadPlacement(0, 0, 0, 0, BuildingEnum.ROAD);
        assertFalse(result, "Should return false when candidate set is empty.");
    }


    @Test
    void testValidateRoadPlacement_withNoValidConnections() {
        ActiveGameService spyService = spy(ags);

        when(agc.getBuildings()).thenReturn(FXCollections.observableList(List.of(STREET)));

        boolean result = spyService.validateRoadPlacement(0, 0, 0, 0, BuildingEnum.ROAD);
        assertFalse(result, "Should return false when no valid connections exist.");
    }

    @Test
    void testValidateBuildingPlacement_withConflictingBuilding() {
        ActiveGameService spyService = spy(ags);

        // Mocking buildings in the cache
        Building conflictingBuilding = mock(Building.class);
        when(conflictingBuilding.x()).thenReturn(1);
        when(conflictingBuilding.z()).thenReturn(-2);
        when(conflictingBuilding.side()).thenReturn(6);

        when(agc.getBuildings()).thenReturn(FXCollections.observableList(List.of(conflictingBuilding)));

        // Validating placement with a conflict
        boolean result = spyService.validateBuildingPlacement(0, 0, 0, 0, BuildingEnum.SETTLEMENT);

        assertFalse(result, "Should return false when there is a conflicting building.");
    }

    @Test
    void testValidateBuildingPlacement_withNoConflicts() {
        ActiveGameService spyService = spy(ags);

        // Mocking an empty building cache
        when(agc.getBuildings()).thenReturn(FXCollections.observableList(List.of(SETTLEMENT_3)));

        // Validating placement with no conflicts
        boolean result = spyService.validateBuildingPlacement(0, 0, 0, 0, BuildingEnum.SETTLEMENT);

        assertTrue(result, "Should return true when there are no conflicting buildings.");
    }

    @Test
    void testCalculateLongestRoad() {
        ActiveGameService spyService = spy(ags);
        when(agc.getBuildings()).thenReturn(FXCollections.observableList(List.of(STREET1, STREET2, STREET3, STREET4)));
        assertEquals(4, spyService.calculateLongestRoad(PLAYER.userId()));

        when(agc.getBuildings()).thenReturn(FXCollections.observableList(List.of(STREET1, STREET2, STREET4)));
        assertEquals(2, spyService.calculateLongestRoad(PLAYER.userId()));
    }
}
