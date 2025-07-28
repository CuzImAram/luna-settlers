package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.io.InputStream;
import java.util.List;
import javafx.geometry.Point2D;
import javafx.scene.image.Image;
import org.jetbrains.annotations.NotNull;

public record Harbor(
    int x,
    int y,
    int z,
    Resources type,
    int side
) {

    public List<HexCorner> getCorners() {
        return List.of(new HexCorner(x, y, z, side, 0), new HexCorner(x, y, z, side, 6));
    }


    public Point2D getRenderPosition(double size, Point2D origin) {
        Axial a = toAxial();
        Point2D coords = HexCoordUtil.axialToPixel(a, size);
        return new Point2D(coords.getX() + origin.getX(), coords.getY() + origin.getY());
    }

    public Axial toAxial() {
        return switch (side) {
            case 1 -> new Axial(x + 1, z - 1);
            case 3 -> new Axial(x + 1, z);
            case 5 -> new Axial(x, z + 1);
            case 7 -> new Axial(x - 1, z + 1);
            case 9 -> new Axial(x - 1, z);
            case 11 -> new Axial(x, z - 1);
            default -> new Axial(0, 0);
        };
    }


    public static final Image EDGE_IMAGE;

    static {
        InputStream in = Harbor.class.getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/map/harbors/trading_platform.png");
        EDGE_IMAGE = in == null ? null : new Image(in);
    }


    @NotNull
    @Override
    public String toString() {
        return "x: " + x + " y: " + y + " z: " + z + " s: " + side;
    }
}
