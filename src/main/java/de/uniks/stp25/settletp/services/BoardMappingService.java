package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.util.List;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Point2D;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class BoardMappingService {

    private final DoubleProperty hexSize = new SimpleDoubleProperty(100);
    private final DoubleProperty offsetX = new SimpleDoubleProperty(0);
    private final DoubleProperty offsetY = new SimpleDoubleProperty(0);

    // update current layout
    public void updateLayout(double hexSize, double offX, double offY) {
        this.hexSize.set(hexSize);
        this.offsetX.set(offX);
        this.offsetY.set(offY);
    }

    @Inject
    public BoardMappingService() {
    }

    /**
     * screen-pixel -> axial-coordinates
     */
    public Axial pixelToAxial(Point2D scenePoint) {
        Point2D boardPoint = scenePoint.subtract(offsetX.get(), offsetY.get());
        return HexCoordUtil.pixelToAxial(boardPoint, hexSize.get());
    }

    /**
     * axial-coordinates → screen-pixel (center of tile)
     */
    public Point2D axialToPixel(Axial axial) {
        Point2D p = HexCoordUtil.axialToPixel(axial, hexSize.get());
        return p.add(offsetX.get(), offsetY.get());
    }

    /**
     * returns tile if avail
     */
    public Tile tileAtPixel(Point2D scenePoint, List<Tile> tiles) {
        Axial a = pixelToAxial(scenePoint);
        return tiles.stream()
            .filter(t -> t.x() == a.q() && t.z() == a.r())
            .findFirst()
            .orElse(null);
    }
}