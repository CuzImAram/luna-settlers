package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.util.*;
import de.uniks.stp25.settletp.util.HexGridUtil.*;
import java.util.*;
import javafx.geometry.*;
import org.jetbrains.annotations.*;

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

    public List<HexCorner> getScreenCorners() {
        Harbor h = rotateToScreen();
        return List.of(new HexCorner(h.x, h.y, h.z, h.side, 0), new HexCorner(h.x, h.y, h.z, h.side, 6));
    }

    public Point2D getRenderPosition(double size, Point2D origin) {
        Axial a = toAxial();
        Point2D coords = HexGridUtil.axialToPixel(a, size);
        return new Point2D(coords.getX() + origin.getX(), coords.getY() + origin.getY());
    }

    public Axial toAxial() {
        return switch (side) {
            case 1 -> new Axial(x+1, z-1);
            case 3 -> new Axial(x+1, z);
            case 5 -> new Axial(x, z+1);
            case 7 -> new Axial(x-1, z+1);
            case 9 -> new Axial(x-1, z);
            case 11 -> new Axial(x, z-1);
            default -> new Axial(0, 0);
        };
    }

    public Harbor rotateToScreen() {
        return new Harbor(-y, -z, -x, type,side+2 % 12);
    }

    public int getTradeRatio() {
        return type == null ? 3 : 2;
    }

    @NotNull
    @Override
    public String toString() {
        return "x: " + x + " y: " + y + " z: " + z + " s: " + side;
    }
}
