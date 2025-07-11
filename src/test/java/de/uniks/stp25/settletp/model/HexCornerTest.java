package de.uniks.stp25.settletp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

class HexCornerTest {

    @Test
    void testBasicConstructorAndToString() {
        HexCorner corner = new HexCorner(1, 2, 3, 4);
        assertEquals(1, corner.x);
        assertEquals(2, corner.y);
        assertEquals(3, corner.z);
        assertEquals(4, corner.side);
        assertTrue(corner.toString().contains("x: 1"));
    }

    @Test
    void testEquals() {
        HexCorner c1 = new HexCorner(1, 2, 3, 4);
        HexCorner c2 = new HexCorner(1, 2, 3, 4);
        HexCorner c3 = new HexCorner(0, 0, 0, 0);

        assertEquals(c1, c2);
        assertNotEquals(c1, c3);
        assertNotEquals(c1, new Object());
    }

    @Test
    void testSecondConstructorCases() {
        // Cases for harborSide with pos triggering updates
        HexCorner c1 = new HexCorner(1, 2, 3, 1, 6);
        assertEquals(2, c1.x);
        assertEquals(2, c1.y);
        assertEquals(2, c1.z);

        HexCorner c2 = new HexCorner(1, 2, 3, 3, 6);
        assertEquals(2, c2.x);
        assertEquals(2, c2.y); // Unchanged
        assertEquals(2, c2.z);

        HexCorner c3 = new HexCorner(1, 2, 3, 3, 0);
        assertEquals(1, c3.x);
        assertEquals(1, c3.y);
        assertEquals(4, c3.z);

        HexCorner c4 = new HexCorner(1, 2, 3, 5, 0);
        assertEquals(1, c4.x);
        assertEquals(1, c4.y);
        assertEquals(4, c4.z);

        HexCorner c5 = new HexCorner(1, 2, 3, 7, 0);
        assertEquals(0, c5.x);
        assertEquals(2, c5.y);
        assertEquals(4, c5.z);

        HexCorner c6 = new HexCorner(1, 2, 3, 9, 0);
        assertEquals(0, c6.x);
        assertEquals(2, c6.y);
        assertEquals(4, c6.z);

        HexCorner c7 = new HexCorner(1, 2, 3, 9, 6);
        assertEquals(1, c7.x);
        assertEquals(3, c7.y);
        assertEquals(2, c7.z);

        HexCorner c8 = new HexCorner(1, 2, 3, 11, 6);
        assertEquals(1, c8.x);
        assertEquals(3, c8.y);
        assertEquals(2, c8.z);

        // Case with no modification
        HexCorner c9 = new HexCorner(1, 2, 3, 1, 0);
        assertEquals(1, c9.x);
        assertEquals(2, c9.y);
        assertEquals(3, c9.z);
    }

    @Test
    void testGetRenderPosition() {
        HexCorner corner = new HexCorner(0, 0, 0, 0);
        double size = 10.0;
        Point2D origin = new Point2D(100, 50);

        Point2D pos = corner.getRenderPosition(size, origin);
        // Der Offset bei side == 0 ist -size im Y!
        assertEquals(100, pos.getX());
        assertEquals(50 - size, pos.getY(), 0.001);

        HexCorner corner2 = new HexCorner(0, 0, 0, 1);
        Point2D pos2 = corner2.getRenderPosition(size, origin);
        // side != 0 -> +size im Y
        assertEquals(100, pos2.getX());
        assertEquals(50 + size, pos2.getY(), 0.001);
    }

}