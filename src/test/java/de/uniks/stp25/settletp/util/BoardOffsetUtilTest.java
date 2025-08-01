package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import java.util.List;
import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.closeTo;

/**
 * Unit tests for {@link BoardOffsetUtil}.
 *
 * The mathematical formulas inside {@link BoardOffsetUtil#computeOffsets(java.util.Collection, double, double, double)}
 * have no conditional branches – therefore a handful of deterministic sample tiles are sufficient to trigger
 * every single line in the implementation and validate the correctness of the returned offset.
 */
class BoardOffsetUtilTest {

    /**
     * A minimal example with just the *centre* tile guarantees that the expected offset is exactly the
     * centre of the surrounding pane (see the algebraic derivation in the code comment below).
     */
    @Test
    void computeOffsets_singleTile_isPaneCentre() {
        // Given a single tile at axial (0,0) – the pixel centre is (0,0) for any hex size
        Tile centre = new Tile(0, 0, 0, TileType.DESERT, 0);

        double hexSize = 10.0;     // arbitrary but >0
        double paneW = 800.0;
        double paneH = 600.0;

        // When
        Point2D off = BoardOffsetUtil.computeOffsets(List.of(centre), hexSize, paneW, paneH);

        // Then – For a solitary tile the algebra simplifies to offX = paneW/2, offY = paneH/2
        assertThat("offX", off.getX(), closeTo(paneW / 2, 1e-9));
        assertThat("offY", off.getY(), closeTo(paneH / 2, 1e-9));
    }

    /**
     * A slightly more complex arrangement checks that the algorithm still centres the *overall board* –
     * i.e. the calculated offset compensates *both* the board position (minimum x/y) and the board size.
     */
    @Test
    void computeOffsets_multipleTiles_boardIsCentred() {
        // Arrange three tiles that expand the board to the east and south-east.
        List<Tile> tiles = List.of(
            new Tile(0, 0, 0, TileType.FOREST, 8),      // centre
            new Tile(1, -1, 0, TileType.MOUNTAINS, 6),   // north-east in cube => axial (1,0)
            new Tile(1, 0, -1, TileType.PASTURE, 4)      // east => axial (1,-1)
        );

        double hexSize = 15.0;
        double paneW = 1000.0;
        double paneH = 700.0;

        // Act
        Point2D off = BoardOffsetUtil.computeOffsets(tiles, hexSize, paneW, paneH);

        // The returned offset is defined so that *after* translation the board’s bounding box
        // occupies the geometrical centre of the pane. Therefore, the *visible* minimum and
        // maximum pixel coordinates must be symmetric around paneW/2 and paneH/2.

        // We verify this by computing the translated extrema and comparing their centre.
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Tile t : tiles) {
            Point2D p = HexCoordUtil.axialToPixel(new HexCoordUtil.Axial(t.x(), t.z()), hexSize);
            minX = Math.min(minX, p.getX() + off.getX());
            minY = Math.min(minY, p.getY() + off.getY());
            maxX = Math.max(maxX, p.getX() + off.getX());
            maxY = Math.max(maxY, p.getY() + off.getY());
        }

        double centreX = (minX + maxX) / 2;
        double centreY = (minY + maxY) / 2;

        assertThat("board centre X", centreX, closeTo(paneW / 2, 1e-9));
        assertThat("board centre Y", centreY, closeTo(paneH / 2, 1e-9));
    }
}

