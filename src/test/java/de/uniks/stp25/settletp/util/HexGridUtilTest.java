package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.HexCoordUtil.Cube;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

/**
 * Pure logic tests for the {@link HexTopologyUtil} and {@link HexCoordUtil} helper class.
 */
class HexGridUtilTest {

    @Test
    void axialCubeRoundTrip() {
        Axial axial = new Axial(3, -2);
        Cube cube = axial.toCube();
        assertEquals(axial, cube.toAxial(), "Cube→Axial must recreate original axial coordinates");
    }

    @Test
    void pixelConversionRoundTrip() {
        Axial original = new Axial(-1, 4);
        double size = 23.7;
        Point2D pixel = HexCoordUtil.axialToPixel(original, size);
        Axial converted = HexCoordUtil.pixelToAxial(pixel, size);
        assertEquals(original, converted,
            "axialToPixel followed by pixelToAxial should lead back to the same hex");
    }

    @Test
    void apiSideToCornerIndexMapping() {
        int[] apiSides = {0, 2, 4, 6, 8, 10};
        int[] expectedIdx = {3, 4, 5, 0, 1, 2};
        for (int i = 0; i < apiSides.length; i++) {
            assertEquals(expectedIdx[i], HexTopologyUtil.apiSideToCornerIndex(apiSides[i]),
                "Unexpected corner index for API side " + apiSides[i]);
        }
    }

    @Test
    void enumerateAdjacentVerticesProducesSixUniqueKeys() {
        List<VertexKey> vertices = HexTopologyUtil.enumerateAdjacentVertices(0, 0);
        assertEquals(6, vertices.size(), "Exactly six vertices must be returned");
        // Ensure uniqueness
        Set<String> unique = new HashSet<>();
        for (VertexKey v : vertices) {
            String key = v.toString();
            assertTrue(unique.add(key), "Duplicate vertex key found: " + key);
        }
    }

    @Test
    void canonicalVertexKeyNormalisation() {
        // Building on side 2 (upper-right) must map to side 6 on neighbouring hex
        Building b = new Building(0, 0, 0, "id", 2, BuildingEnum.SETTLEMENT, "game", "player");
        String canon = HexTopologyUtil.canonicalVertexKey(b);
        assertEquals("1,0,-1|6", canon, "Canonical key for (0,0,0,side2) must be (1,0,-1|6)");
    }

    @Test
    void enumerateAdjacentRoadsReturnsSixEdges() {
        List<RoadKey> roads = HexTopologyUtil.enumerateAdjacentRoads(0, 0);
        assertEquals(6, roads.size(), "Exactly six road keys expected");

        // The first edge follows the documented order (q+1,r-1) side 7
        RoadKey first = roads.getFirst();
        assertEquals(1, first.x());
        assertEquals(-1, first.z());
        assertEquals(7, first.side());

        // Ensure uniqueness of road definitions (same x,z,side not repeated)
        assertEquals(new HashSet<>(roads).size(), roads.size(), "Road keys must be unique");
    }

    @Test
    void edgeCenterLiesBetweenCorners() {
        Point2D center = new Point2D(100, 100);
        double size = 10;
        Point2D[] corners = HexCoordUtil.getHexCorners(center, size);
        Point2D edgeMid = HexCoordUtil.getEdgeCenter(center, size, 0);
        // Edge 0 is between corner 0 and 1 – midpoint should be average of these two points
        Point2D expected = new Point2D((corners[0].getX() + corners[1].getX()) / 2,
            (corners[0].getY() + corners[1].getY()) / 2);
        assertEquals(expected.getX(), edgeMid.getX(), 1e-6);
        assertEquals(expected.getY(), edgeMid.getY(), 1e-6);
    }
}
