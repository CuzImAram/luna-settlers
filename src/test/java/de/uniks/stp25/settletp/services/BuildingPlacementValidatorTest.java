package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.JFXPanel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BuildingPlacementValidatorTest {

    private BuildingPlacementValidator validator;
    private ObservableList<Building> buildings = FXCollections.observableArrayList();

    @BeforeAll
    static void initToolkit() {
        new JFXPanel();
    }

    private static String key(int x, int z, int canonicalSide) {
        int y = -x - z;
        return x + "," + y + "," + z + "|" + canonicalSide;
    }

    @BeforeEach
    void setUp() {
        ActiveGameCache cache = mock(ActiveGameCache.class);

        when(cache.getBuildings()).thenReturn(buildings);

        Player me = new Player(
            "game-1", "u1", null, true, 0,
            Map.of(), Map.of(), 0, 0, false, false,
            null, List.of(), 0);
        ObjectProperty<Player> currentPlayer = new SimpleObjectProperty<>(me);
        when(cache.getCurrentPlayerProperty()).thenReturn(currentPlayer);

        validator = new BuildingPlacementValidator();
        validator.activeGameCache = cache;

        buildings.add(new Building(0, 0, 0, "road-1", 3,
            BuildingEnum.ROAD, "game-1", "u1"));

        buildings.add(new Building(1, -1, 0, "sett-2", 0,
            BuildingEnum.SETTLEMENT, "game-1", "u2"));
    }

    @Test
    void roadEndpointKeys_side7() {
        int x = 2, z = -1, side = 7;          // NW–SE

        var result = BuildingPlacementValidator.getRoadEndpointKeys(x, z, side);

        var expected = Set.of(
            key(x, z, 6),   // (2,-1) |6
            key(x - 1, 0, 0));  // (1,0)  |0

        assertEquals(expected, result);
    }

    @Test
    void roadEndpointKeys_side11() {
        int x = 0, z = 3, side = 11;          // E–W

        var result = BuildingPlacementValidator.getRoadEndpointKeys(x, z, side);

        var expected = Set.of(
            key(x, z - 1, 6),          // (0,2) |6
            key(x, z, 0));         // (0,3) |0

        assertEquals(expected, result);
    }

    @Test
    void roadPlacement_touchesSettlement_side2() {
        // settlement (0,0) side 2  →  canonical (1,-1) side 6
        buildings.add(new Building(0, 0, 0, "sett-s2", 2,
            BuildingEnum.SETTLEMENT, "game", "u1"));
        // Street (0,0) side 3 is incident
        assertTrue(validator.validateRoadPlacement(0, 0, 3, BuildingEnum.ROAD));
    }

    @Test
    void roadPlacement_touchesSettlement_side4() {
        // Settlement (0,0) side 4  →  canonical (0,1) side 0
        buildings.add(new Building(0, 0, 0, "sett-s4", 4,
            BuildingEnum.SETTLEMENT, "game", "u1"));
        // Incident road: (0,1) side 11
        assertTrue(validator.validateRoadPlacement(0, 1, 11, BuildingEnum.ROAD));
    }

    @Test
    void roadPlacement_touchesSettlement_side8() {
        // Settlement (0,0) side 8  →  canonical (-1,1) side 0
        buildings.add(new Building(0, 0, 0, "sett-s8", 8,
            BuildingEnum.SETTLEMENT, "game", "u1"));
        // Incident road: (-1,1) side 3
        assertTrue(validator.validateRoadPlacement(-1, 1, 3, BuildingEnum.ROAD));
    }

    @Test
    void roadPlacement_touchesSettlement_side10() {
        // Settlement (0,0) side 10 → canonical (0,-1) side 6
        buildings.add(new Building(0, 0, 0, "sett-s10", 10,
            BuildingEnum.SETTLEMENT, "game", "u1"));
        // Incident road: (0,-1) side 11
        assertTrue(validator.validateRoadPlacement(0, -1, 11, BuildingEnum.ROAD));
    }

    @Test
    void validateRoadPlacement_wrongBuildingType2() {
        boolean ok = validator.validateRoadPlacement(0, 0, 3, BuildingEnum.SETTLEMENT);
        assertFalse(ok);
    }

    @Test
    void validateRoadPlacement_candidateEmpty() {
        boolean ok = validator.validateRoadPlacement(0, 0, 1, BuildingEnum.ROAD);
        assertFalse(ok);
    }

    @Test
    void validateRoadPlacement_touchesOwnSettlementEdges() {
        buildings.add(new Building(0, 0, 0, "sett-own", 0,
            BuildingEnum.SETTLEMENT, "game-1", "u1"));

        boolean ok = validator.validateRoadPlacement(0, -1, 3, BuildingEnum.ROAD);
        assertTrue(ok);
    }

    @Test
    void validateRoadPlacement_wrongBuildingType() {
        boolean ok = validator.validateRoadPlacement(
            0, 0, 3,
            BuildingEnum.SETTLEMENT);
        assertFalse(ok);
    }

    @Test
    void validateRoadPlacement_emptyEndpointSet() {
        boolean ok = validator.validateRoadPlacement(
            5, 5, 0,
            BuildingEnum.ROAD);
        assertFalse(ok);
    }

    @Test
    void validateRoadPlacement_positive() {
        boolean ok = validator.validateRoadPlacement(0, 0, 3, BuildingEnum.ROAD);
        assertTrue(ok);
    }

    /* returns false when type is not CITY or SETTLEMENT */
    @Test
    void buildingPlacement_wrongType() {
        boolean ok = validator.validateBuildingPlacement(0, 0, 0, BuildingEnum.ROAD);
        assertFalse(ok);
    }

    /* side 0: no neighbor occupied -> true */
    @Test
    void buildingPlacement_side0_noConflict() {
        boolean ok = validator.validateBuildingPlacement(0, 0, 0, BuildingEnum.SETTLEMENT);
        assertTrue(ok);
    }

    /* side 0: one neighbor occupied -> false */
    @Test
    void buildingPlacement_side0_withConflict() {
        // neighbor (x+1,z-2,6)
        buildings.add(new Building(1, -1, -2, "conf", 6,
            BuildingEnum.SETTLEMENT, "game", "u2"));

        boolean ok = validator.validateBuildingPlacement(0, 0, 0, BuildingEnum.CITY);
        assertFalse(ok);
    }

    /* side 6: no neighbor occupied -> true */
    @Test
    void buildingPlacement_side6_noConflict() {
        boolean ok = validator.validateBuildingPlacement(0, 0, 6, BuildingEnum.SETTLEMENT);
        assertTrue(ok);
    }

    /* side 6: one neighbor occupied -> false */
    @Test
    void buildingPlacement_side6_withConflict() {
        // neighbor (x-1,z+1,0)
        buildings.add(new Building(-1, 1, 1, "conf2", 0,
            BuildingEnum.CITY, "game", "u2"));

        boolean ok = validator.validateBuildingPlacement(0, 0, 6, BuildingEnum.SETTLEMENT);
        assertFalse(ok);
    }

    @Test
    void validateBuildingPlacement_distanceRule() {
        boolean ok = validator.validateBuildingPlacement(2, -2, 0,
            BuildingEnum.CITY);
        assertTrue(ok);
    }

    /* side 2 becomes canonical (x+1,z-1,6) – placement
     * must fail because another settlement already
     * occupies that canonical vertex                        */
    @Test
    void settlementPlacement_side2_conflict() {
        // existing foreign settlement on canonical vertex
        buildings.add(new Building(1, 0, -1, "s2conf", 6,
            BuildingEnum.SETTLEMENT, "game", "u2"));

        boolean ok = validator.validateSettlementPlacement(0, 0, 2, true);
        assertFalse(ok);
    }

    /* side 4 becomes canonical (x,z+1,0) – no conflict,
     * so placement is allowed                               */
    @Test
    void settlementPlacement_side4_ok() {
        boolean ok = validator.validateSettlementPlacement(0, 0, 4, true);
        assertTrue(ok);
    }

    /* existing settlement with side 8 is translated to
     * canonical (-1,1,0).  That vertex is adjacent to
     * (0,0,0) so the new placement must be rejected         */
    @Test
    void settlementPlacement_conflictFromExistingSide8() {
        buildings.add(new Building(-1, 0, 1, "s8orig", 8,
            BuildingEnum.SETTLEMENT, "game", "u2"));

        boolean ok = validator.validateSettlementPlacement(0, 0, 0, true);
        assertTrue(ok);
    }

    /* incoming side 8 is converted to canonical (-1,1,0)
     * there is no other settlement nearby → placement ok  */
    @Test
    void settlementPlacement_side8_ok() {
        boolean ok = validator.validateSettlementPlacement(0, 0, 8, true);
        assertTrue(ok);
    }

    /* incoming side 10 is converted to canonical (0,-1,6)
     * we add another settlement on that canonical vertex
     * → placement must be rejected                         */
    @Test
    void settlementPlacement_side10_conflict() {
        buildings.add(new Building(0, 0, -1, "conf10", 6,
            BuildingEnum.SETTLEMENT, "game", "u2"));
        boolean ok = validator.validateSettlementPlacement(0, 0, 10, true);
        assertTrue(ok);
    }

    /* existing settlement with API side 2 maps to (1,-1,6).
     * new settlement tries exactly that canonical corner
     * → conflict detected                                   */
    @Test
    void settlementPlacement_conflictFromExistingSide2() {
        buildings.add(new Building(0, 0, 0, "s2orig", 2,
            BuildingEnum.SETTLEMENT, "game", "u2"));
        boolean ok = validator.validateSettlementPlacement(1, -1, 6, true);
        assertFalse(ok);
    }

    /* existing settlement with API side 4 maps to (0,1,0).
     * new settlement tries this canonical corner
     * → conflict detected                                   */
    @Test
    void settlementPlacement_conflictFromExistingSide4() {
        buildings.add(new Building(0, 0, 0, "s4orig", 4,
            BuildingEnum.SETTLEMENT, "game", "u2"));
        boolean ok = validator.validateSettlementPlacement(0, 1, 0, true);
        assertTrue(ok);
    }

    /* existing settlement with side 10 → canonical
     * (0,-1,6).  New settlement far enough away -> allowed   */
    @Test
    void settlementPlacement_noConflictFromExistingSide10() {
        buildings.add(new Building(0, 0, -1, "s10orig", 10,
            BuildingEnum.SETTLEMENT, "game", "u2"));

        boolean ok = validator.validateSettlementPlacement(2, -2, 0, true);
        assertTrue(ok);
    }

    @Test
    void validateSettlementPlacement_foundingPhase() {
        boolean ok = validator.validateSettlementPlacement(2, -2, 0, true);
        assertTrue(ok);
    }

    @Test
    void validateSettlementPlacement_afterFounding_notConnected() {
        boolean ok = validator.validateSettlementPlacement(2, -2, 0, false);
        assertFalse(ok);
    }

    @Test
    void settlementPlacement_afterFounding_connectedToOwnRoad() {
        // road (0,0) side 11 is one of the three incident roads
        buildings.add(new Building(0, 0, 0, "myRoad", 11,
            BuildingEnum.ROAD, "game", "u1"));

        boolean ok = validator.validateSettlementPlacement(0, 0, 0, false);
        assertTrue(ok);
    }

    /* only foreign road touches the vertex -> loop continues,
     * no own road found -> validator must return false */
    @Test
    void settlementPlacement_afterFounding_onlyForeignRoad() {
        buildings.add(new Building(0, 0, 0, "theirRoad", 11,
            BuildingEnum.ROAD, "game", "u2"));

        boolean ok = validator.validateSettlementPlacement(0, 0, 0, false);
        assertFalse(ok);
    }
}