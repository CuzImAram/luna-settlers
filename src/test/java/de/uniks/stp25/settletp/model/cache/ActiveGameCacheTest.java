package de.uniks.stp25.settletp.model.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for helper methods inside {@link ActiveGameCache}. At the moment we focus on the
 * canonicalisation logic that guarantees a unique key for every physical road independent of the
 * tile (x,y,z,side) tuple that is used to address it.
 */
class ActiveGameCacheTest {

    @Test
    @DisplayName("canonicalRoadKey returns identical key for both representations of the same road – orientation side 3")
    void canonicalRoadKey_sameRoad_side3() {
        // Road on tile (0,0,0) side 3 (edgeIdx 1 – East ↔ West)
        Building roadA = new Building(0, 0, 0, null, 3, BuildingEnum.ROAD, null, null);

        // Same physical road referenced from its neighbouring tile at (1,0,-1)
        Building roadB = new Building(1, 0, -1, null, 3, BuildingEnum.ROAD, null, null);

        String keyA = ActiveGameCache.canonicalRoadKey(roadA);
        String keyB = ActiveGameCache.canonicalRoadKey(roadB);

        assertEquals(keyA, keyB, "Canonical keys must be identical for the same physical road");
    }

    @Test
    @DisplayName("canonicalRoadKey returns identical key for both representations – orientation side 7")
    void canonicalRoadKey_sameRoad_side7() {
        // Road on tile (0,0,0) side 7 (edgeIdx 5 – NE ↔ SW)
        Building roadA = new Building(0, 0, 0, null, 7, BuildingEnum.ROAD, null, null);

        // Neighbouring tile that shares this road is at axial (0,1) ⇒ cube (0,-1,1)
        Building roadB = new Building(0, -1, 1, null, 7, BuildingEnum.ROAD, null, null);

        String keyA = ActiveGameCache.canonicalRoadKey(roadA);
        String keyB = ActiveGameCache.canonicalRoadKey(roadB);

        assertEquals(keyA, keyB, "Canonical keys must match irrespective of tile reference");
    }

    @Test
    @DisplayName("canonicalRoadKey emits different keys for different roads")
    void canonicalRoadKey_differentRoads() {
        Building roadEast = new Building(0, 0, 0, null, 3, BuildingEnum.ROAD, null, null);
        Building roadDiagonal = new Building(0, 0, 0, null, 7, BuildingEnum.ROAD, null, null);

        String keyEast = ActiveGameCache.canonicalRoadKey(roadEast);
        String keyDiag = ActiveGameCache.canonicalRoadKey(roadDiagonal);

        assertNotEquals(keyEast, keyDiag, "Different physical roads must yield different keys");
    }
}
