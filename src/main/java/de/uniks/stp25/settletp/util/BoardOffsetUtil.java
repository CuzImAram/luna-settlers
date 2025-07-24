package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.util.Collection;
import javafx.geometry.Point2D;

public final class BoardOffsetUtil {

    private BoardOffsetUtil() {
    }

    public static Point2D computeOffsets(Collection<Tile> tiles,
        double hexSize,
        double paneW,
        double paneH) {

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

        for (Tile t : tiles) {
            Point2D p = HexCoordUtil.axialToPixel(new Axial(t.x(), t.z()), hexSize);
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
        }

        double hexWidth = Math.sqrt(3) * hexSize;
        double boardW = (maxX - minX) + hexWidth;
        double boardH = (maxY - minY) + hexSize * 2;

        double offX = (paneW - boardW) / 2 - minX + hexWidth / 2;
        double offY = (paneH - boardH) / 2 - minY + hexSize;

        return new Point2D(offX, offY);
    }
}