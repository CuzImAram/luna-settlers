package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import javafx.geometry.Point2D;

public class HexCorner {

    public int x;
    public int y;
    public int z;
    public final int side;

    public HexCorner(int x, int y, int z, int side) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.side = side;
    }

    public HexCorner(int x, int y, int z, int harborSide, int pos) {
        this.side = pos;
        this.x = x;
        this.y = y;
        this.z = z;
        switch (harborSide) {
            case 1 -> {
                if (pos == 6) {
                    this.x = x + 1;
                    this.z = z - 1;
                }
            }
            case 3 -> {
                if (pos == 6) {
                    this.x = x + 1;
                    this.z = z - 1;
                } else {
                    this.y = y - 1;
                    this.z = z + 1;
                }
            }
            case 5 -> {
                if (pos == 0) {
                    this.y = y - 1;
                    this.z = z + 1;
                }
            }
            case 7 -> {
                if (pos == 0) {
                    this.x = x - 1;
                    this.z = z + 1;
                }
            }
            case 9 -> {
                if (pos == 0) {
                    this.x = x - 1;
                    this.z = z + 1;
                } else {
                    this.y = y + 1;
                    this.z = z - 1;
                }
            }
            case 11 -> {
                if (pos == 6) {
                    this.y = y + 1;
                    this.z = z - 1;
                }
            }
        }
    }

    public Point2D getRenderPosition(double size, Point2D origin) {
        Axial a = new Axial(x, z);
        Point2D coords = HexCoordUtil.axialToPixel(a, size);
        double offset = side == 0 ? -size : size;
        return new Point2D(coords.getX() + origin.getX(), coords.getY() + origin.getY() + offset);
    }

    @Override
    public String toString() {
        return "x: " + x + " y: " + y + " z: " + z + " s: " + side;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof HexCorner other) {
            return this.x == other.x && this.y == other.y && this.z == other.z
                && this.side == other.side;
        } else {
            return super.equals(obj);
        }
    }
}
